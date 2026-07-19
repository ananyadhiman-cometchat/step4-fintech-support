package com.fin.support.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuthResponse {
    private String token;

    @JsonProperty("cometchat_auth_token")
    private String cometchatAuthToken;

    private UserDto user;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class UserDto {
        private String uid;
        private String name;
        private String role;
        @JsonProperty("avatar_url")
        private String avatarUrl;
    }
}
