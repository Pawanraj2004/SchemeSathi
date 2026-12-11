package com.schemeengine.backend.controller;

import com.schemeengine.backend.dto.AuthRequest;
import com.schemeengine.backend.dto.LoginRequest;
import com.schemeengine.backend.service.AuthService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    public String register(
            @Valid @RequestBody AuthRequest request
    ) {
        return authService.register(request);
    }

    @PostMapping("/login")
    public String login(
            @Valid @RequestBody LoginRequest request
    ) {
        return authService.login(request);
    }
}