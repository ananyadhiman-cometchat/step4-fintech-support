package com.fin.support.service;

import com.fin.support.dto.AuthRequest;
import com.fin.support.dto.AuthResponse;
import com.fin.support.dto.SignupRequest;
import com.fin.support.entity.User;
import com.fin.support.repository.UserRepository;
import com.fin.support.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final CometChatService cometChatService;

    public AuthResponse login(AuthRequest request) {
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials"));

        if (!user.isActive()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Account is disabled");
        }

        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials");
        }

        return buildResponse(user);
    }

    public AuthResponse signup(SignupRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Email already in use");
        }

        User.Role role = User.Role.customer;
        if (request.getRole() != null) {
            try {
                role = User.Role.valueOf(request.getRole());
            } catch (IllegalArgumentException e) {
                throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Invalid role");
            }
        }

        String uid = "fin-usr-" + UUID.randomUUID().toString().substring(0, 8);
        User user = User.builder()
                .uid(uid)
                .name(request.getName())
                .email(request.getEmail())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .role(role)
                .avatarUrl(request.getAvatarUrl() != null ? request.getAvatarUrl()
                        : "https://i.pravatar.cc/150?u=" + uid)
                .isActive(true)
                .build();

        userRepository.save(user);
        return buildResponse(user);
    }

    private AuthResponse buildResponse(User user) {
        String token = jwtService.generateToken(user.getUid(), user.getRole().name());
        // Provision user in CometChat (idempotent — 409 = already exists = ok) and mint
        // a fresh auth token. Runs on both login and signup so seeded/demo accounts that
        // exist only in the app DB self-heal into CometChat on first login.
        String cometChatAuthToken = cometChatService.provisionAndGetToken(user);
        return AuthResponse.builder()
                .token(token)
                .cometchatAuthToken(cometChatAuthToken)
                .user(AuthResponse.UserDto.builder()
                        .uid(user.getUid())
                        .name(user.getName())
                        .role(user.getRole().name())
                        .avatarUrl(user.getAvatarUrl())
                        .build())
                .build();
    }
}
