package com.tcmmall.controller;

import com.tcmmall.annotation.PublicApi;
import com.tcmmall.dto.AccountRequests.*;
import com.tcmmall.entity.User;
import com.tcmmall.mapper.UserMapper;
import com.tcmmall.security.AuthContext;
import com.tcmmall.service.UserService;
import com.tcmmall.vo.Result;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
public class UserController {
    private final UserService accounts;
    private final UserMapper users;
    private final AuthContext auth;

    @PublicApi
    @PostMapping("/login")
    public Result<UserService.LoginResult> login(@Valid @RequestBody Login request) {
        return Result.success(accounts.login(request));
    }

    @PublicApi
    @PostMapping("/register")
    public Result<Void> register(@Valid @RequestBody Register request) {
        accounts.register(request);
        return Result.success();
    }

    @PostMapping("/logout")
    public Result<Void> logout() {
        users.revokeTokens(auth.userId());
        return Result.success();
    }

    @GetMapping("/info")
    public Result<User> info() {
        return Result.success(users.selectById(auth.userId()));
    }

    @PutMapping("/update")
    public Result<Void> update(@Valid @RequestBody Profile request) {
        users.update(auth.userId(), request);
        return Result.success();
    }

    @PutMapping("/password")
    public Result<Void> password(@Valid @RequestBody Password request) {
        accounts.changePassword(auth.userId(), request);
        return Result.success();
    }
}
