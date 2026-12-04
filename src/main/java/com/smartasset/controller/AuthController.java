package com.smartasset.controller;

import com.smartasset.config.AuthInterceptor;
import com.smartasset.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        return Map.of(
                "status", "UP",
                "application", "Smart Asset Warranty, Service & Maintenance Management System"
        );
    }

    @PostMapping("/auth/register")
    public Map<String, Object> register(@RequestBody Map<String, String> payload) {
        return authService.register(
                payload.get("fullName"),
                payload.get("email"),
                payload.get("password"),
                payload.get("phone")
        );
    }

    @PostMapping("/auth/login")
    public Map<String, Object> login(@RequestBody Map<String, String> payload) {
        return authService.login(payload.get("email"), payload.get("password"));
    }

    @GetMapping("/auth/me")
    public Object me(HttpServletRequest request) {
        Long userId = (Long) request.getAttribute(AuthInterceptor.USER_ID_ATTR);
        return authService.getUserById(userId);
    }
}

