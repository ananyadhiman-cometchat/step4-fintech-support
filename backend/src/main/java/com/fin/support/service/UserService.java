package com.fin.support.service;

import com.fin.support.dto.CreateUserRequest;
import com.fin.support.dto.PagedResponse;
import com.fin.support.dto.UpdateUserRequest;
import com.fin.support.dto.UserDto;
import com.fin.support.entity.User;
import com.fin.support.repository.UserRepository;
import com.fin.support.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public PagedResponse<UserDto> listUsers(String query, int page, int limit) {
        if (!SecurityUtils.isAdmin()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Admin access required");
        }
        PageRequest pr = PageRequest.of(page - 1, limit);
        Page<User> result = (query != null && !query.isBlank())
                ? userRepository.searchByNameOrEmail(query, pr)
                : userRepository.findAll(pr);
        return PagedResponse.of(result.map(UserDto::from).toList(), page, limit, result.getTotalElements());
    }

    public UserDto getUser(String uid) {
        String currentUid = SecurityUtils.currentUid();
        if (!SecurityUtils.isAdmin() && !uid.equals(currentUid)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
        }
        return userRepository.findById(uid)
                .map(UserDto::from)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }

    public UserDto updateUser(String uid, UpdateUserRequest request) {
        String currentUid = SecurityUtils.currentUid();
        if (!SecurityUtils.isAdmin() && !uid.equals(currentUid)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
        }
        User user = userRepository.findById(uid)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        if (request.getName() != null) user.setName(request.getName());
        if (request.getAvatarUrl() != null) user.setAvatarUrl(request.getAvatarUrl());
        if (request.getRole() != null && SecurityUtils.isAdmin()) {
            try {
                user.setRole(User.Role.valueOf(request.getRole()));
            } catch (IllegalArgumentException e) {
                throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Invalid role");
            }
        }
        return UserDto.from(userRepository.save(user));
    }

    public void disableUser(String uid) {
        if (!SecurityUtils.isAdmin()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Admin access required");
        }
        User user = userRepository.findById(uid)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        user.setActive(false);
        userRepository.save(user);
    }

    public UserDto createUser(CreateUserRequest request) {
        if (!SecurityUtils.isAdmin()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Admin access required");
        }
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Email already in use");
        }
        User.Role role;
        try {
            role = User.Role.valueOf(request.getRole());
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Invalid role");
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
        return UserDto.from(userRepository.save(user));
    }
}
