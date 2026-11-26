package com.pdi.tracker.controllers;

import com.pdi.tracker.dto.ChangePasswordRequest;
import com.pdi.tracker.dto.LoginRequest;
import com.pdi.tracker.dto.LoginResponse;
import com.pdi.tracker.services.AuthService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    @Autowired
    private AuthService authService;

    // ── Login (public, rate-limited) ──────────────────
    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@RequestBody @Valid LoginRequest request,
                                               HttpServletRequest httpRequest,
                                               HttpServletResponse httpResponse) {
        return ResponseEntity.ok(authService.login(request, httpRequest, httpResponse));
    }

    // ── Change Password (signed-in user) ──────────────
    @PostMapping("/change-password")
    public ResponseEntity<Void> changePassword(@RequestBody @Valid ChangePasswordRequest request,
                                               Authentication authentication,
                                               HttpServletRequest httpRequest) {
        authService.changePassword(request, authentication.getName(), httpRequest);
        return ResponseEntity.noContent().build();
    }

    // ── Logout (signed-in user) ───────────────────────
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(Authentication authentication,
                                       HttpServletRequest httpRequest,
                                       HttpServletResponse httpResponse) {
        authService.logout(authentication, httpRequest, httpResponse);
        return ResponseEntity.noContent().build();
    }
}