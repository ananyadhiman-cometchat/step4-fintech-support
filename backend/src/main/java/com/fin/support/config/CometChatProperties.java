package com.fin.support.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "cometchat")
@Data
public class CometChatProperties {
    private String appId;
    private String region = "us";
    /** fullAccess REST API key — server-side only, never exposed to clients */
    private String restApiKey;
    /** authOnly key — fallback for dev if restApiKey is absent */
    private String authKey;
    private boolean enabled = true;

    public boolean isConfigured() {
        return enabled
                && appId != null && !appId.isBlank()
                && region != null && !region.isBlank()
                && ((restApiKey != null && !restApiKey.isBlank())
                    || (authKey != null && !authKey.isBlank()));
    }

    public String effectiveApiKey() {
        if (restApiKey != null && !restApiKey.isBlank()) return restApiKey;
        return authKey != null ? authKey : "";
    }
}
