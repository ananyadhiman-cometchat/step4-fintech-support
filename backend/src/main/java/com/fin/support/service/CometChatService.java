package com.fin.support.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fin.support.config.CometChatProperties;
import com.fin.support.entity.User;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.*;

/**
 * Wraps CometChat REST API calls needed by the auth path.
 *
 * Strategy: createOrUpdateUser (409 = already-exists = ok) then mint auth token.
 * Both operations happen on every login AND signup so seeded/demo accounts
 * that exist only in the app DB self-heal into CometChat on first login.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class CometChatService {

    private final CometChatProperties props;
    private final ObjectMapper objectMapper;

    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    /**
     * Idempotently provisions the user in CometChat and returns a fresh auth token.
     * Returns empty string when CometChat is disabled or credentials are missing.
     * Logs but never throws — a CometChat failure must not block the app login.
     */
    public String provisionAndGetToken(User user) {
        if (!props.isConfigured()) {
            log.debug("CometChat not configured — skipping provisioning for uid={}", user.getUid());
            return "";
        }
        try {
            ensureUser(user);
            return mintAuthToken(user.getUid());
        } catch (Exception e) {
            log.error("CometChat provisioning failed for uid={}: {}", user.getUid(), e.getMessage());
            return "";
        }
    }

    /** POST /v3/users — creates the user; 409 (already exists) is treated as success. */
    private void ensureUser(User user) throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("uid", user.getUid());
        body.put("name", user.getName());
        if (user.getAvatarUrl() != null && !user.getAvatarUrl().isBlank()) {
            body.put("avatar", user.getAvatarUrl());
        }
        List<String> tags = roleTags(user.getRole());
        if (!tags.isEmpty()) {
            body.put("tags", tags);
        }

        HttpResponse<String> resp = httpPostResponse("/users", body);
        int status = resp.statusCode();
        if (status == 200 || status == 201 || isAlreadyExists(resp)) {
            log.debug("CometChat ensureUser uid={} status={}", user.getUid(), status);
        } else {
            // include the body — a bare status hides WHICH error this was, and the already-exists
            // case is only distinguishable by error.code.
            throw new RuntimeException("CometChat createUser returned HTTP " + status
                    + " body=" + String.valueOf(resp.body()));
        }
    }

    /** POST /v3/users/{uid}/auth_tokens — mints a fresh CometChat auth token. */
    private String mintAuthToken(String uid) throws Exception {
        String url = baseUrl() + "/users/" + encode(uid) + "/auth_tokens";
        HttpRequest req = buildRequest(url, "{}");
        HttpResponse<String> resp = HTTP.send(req, HttpResponse.BodyHandlers.ofString());

        if (resp.statusCode() == 200 || resp.statusCode() == 201) {
            @SuppressWarnings("unchecked")
            Map<String, Object> root = objectMapper.readValue(resp.body(), Map.class);
            @SuppressWarnings("unchecked")
            Map<String, Object> data = (Map<String, Object>) root.get("data");
            if (data != null && data.get("authToken") instanceof String token) {
                return token;
            }
        }
        log.warn("CometChat auth_tokens returned {} for uid={}", resp.statusCode(), uid);
        return "";
    }

    private HttpResponse<String> httpPostResponse(String path, Map<String, Object> body) throws Exception {
        String json = objectMapper.writeValueAsString(body);
        String url = baseUrl() + path;
        return HTTP.send(buildRequest(url, json), HttpResponse.BodyHandlers.ofString());
    }

    /**
     * True when a createUser response means "this uid already exists" — which CometChat signals with
     * HTTP 400 + error.code ERR_UID_ALREADY_EXISTS, NOT the conventional 409 Conflict. Treating only
     * 409 as already-exists makes createUser non-idempotent: the FIRST login for a user succeeds (201)
     * and every login after that throws, so the user gets an empty cometchat_auth_token and their chat
     * silently stops working.
     */
    private boolean isAlreadyExists(HttpResponse<String> resp) {
        if (resp.statusCode() == 409) {
            return true;
        }
        if (resp.statusCode() != 400 || resp.body() == null) {
            return false;
        }
        return resp.body().contains("ERR_UID_ALREADY_EXISTS");
    }

    private HttpRequest buildRequest(String url, String jsonBody) {
        return HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(10))
                .header("Content-Type", "application/json")
                .header("appId", props.getAppId())
                .header("apiKey", props.effectiveApiKey())
                .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                .build();
    }

    private String baseUrl() {
        return "https://" + props.getAppId() + ".api-" + props.getRegion() + ".cometchat.io/v3";
    }

    private static String encode(String s) {
        return java.net.URLEncoder.encode(s, java.nio.charset.StandardCharsets.UTF_8);
    }

    /** Maps fin app roles to CometChat tags used for routing / group membership. */
    private static List<String> roleTags(User.Role role) {
        return switch (role) {
            case admin    -> List.of("fin-admin", "fin-staff");
            case manager  -> List.of("fin-manager", "fin-staff");
            case agent    -> List.of("fin-agent", "fin-staff");
            case customer -> List.of("fin-customer");
            case guest    -> List.of("fin-guest");
        };
    }
}
