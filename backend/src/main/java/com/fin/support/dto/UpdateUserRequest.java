package com.fin.support.dto;

import lombok.Data;

@Data
public class UpdateUserRequest {
    private String name;
    private String avatarUrl;
    private String role;
}
