package com.fin.support.controller;

import com.fin.support.dto.*;
import com.fin.support.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping
    public PagedResponse<UserDto> listUsers(
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int limit) {
        return userService.listUsers(q, page, limit);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserDto createUser(@Valid @RequestBody CreateUserRequest request) {
        return userService.createUser(request);
    }

    @GetMapping("/{uid}")
    public UserDto getUser(@PathVariable String uid) {
        return userService.getUser(uid);
    }

    @PatchMapping("/{uid}")
    public UserDto updateUser(@PathVariable String uid, @RequestBody UpdateUserRequest request) {
        return userService.updateUser(uid, request);
    }

    @DeleteMapping("/{uid}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void disableUser(@PathVariable String uid) {
        userService.disableUser(uid);
    }
}
