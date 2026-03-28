package com.shivang.codesync.controller;

import com.shivang.codesync.dto.AuthDto;
import com.shivang.codesync.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @Autowired
    private AuthService authService;

    /**
     * POST /api/auth/register
     * Body: { "username": "alice", "email": "alice@example.com", "password": "secret123" }
     * Returns: { "token": "eyJ...", "username": "alice", "email": "alice@example.com" }
     */
    @PostMapping("/register")
    public ResponseEntity<AuthDto.AuthResponse> register(@Valid @RequestBody AuthDto.RegisterRequest request) {
        return ResponseEntity.ok(authService.register(request));
    }

    /**
     * POST /api/auth/login
     * Body: { "username": "alice", "password": "secret123" }
     * Returns: { "token": "eyJ...", "username": "alice", "email": "alice@example.com" }
     */
    @PostMapping("/login")
    public ResponseEntity<AuthDto.AuthResponse> login(@Valid @RequestBody AuthDto.LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }
}
