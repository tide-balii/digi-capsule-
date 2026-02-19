package com.digicapsule.api.controllers;

import com.digicapsule.api.controllers.dto.AuthResponse;
import com.digicapsule.api.controllers.dto.LoginRequest;
import com.digicapsule.api.controllers.dto.RegisterRequest;
import com.digicapsule.api.services.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final com.digicapsule.api.utils.CookieUtil cookieUtil;

    @PostMapping("/register")
    public ResponseEntity<com.digicapsule.api.controllers.dto.SimpleResponse> register(
            @RequestBody @Valid RegisterRequest request,
            jakarta.servlet.http.HttpServletResponse response) {
        AuthResponse auth = authService.register(request);
        cookieUtil.addAccessCookie(response, auth.getAccessToken());
        return ResponseEntity
                .ok(new com.digicapsule.api.controllers.dto.SimpleResponse(true, "Registered successfully"));
    }

    @PostMapping("/login")
    public ResponseEntity<com.digicapsule.api.controllers.dto.SimpleResponse> login(
            @RequestBody @Valid LoginRequest request,
            jakarta.servlet.http.HttpServletResponse response) {
        AuthResponse auth = authService.login(request);
        cookieUtil.addAccessCookie(response, auth.getAccessToken());
        return ResponseEntity
                .ok(new com.digicapsule.api.controllers.dto.SimpleResponse(true, "Logged in successfully"));
    }

    @PostMapping("/logout")
    public ResponseEntity<com.digicapsule.api.controllers.dto.SimpleResponse> logout(
            jakarta.servlet.http.HttpServletResponse response) {
        cookieUtil.clearAccessCookie(response);
        return ResponseEntity
                .ok(new com.digicapsule.api.controllers.dto.SimpleResponse(true, "Logged out successfully"));
    }

    @org.springframework.web.bind.annotation.GetMapping("/session")
    public ResponseEntity<com.digicapsule.api.controllers.dto.SimpleResponse> getSession(
            java.security.Principal principal) {
        if (principal != null) {
            return ResponseEntity.ok(new com.digicapsule.api.controllers.dto.SimpleResponse(true, principal.getName()));
        }
        return ResponseEntity.status(401)
                .body(new com.digicapsule.api.controllers.dto.SimpleResponse(false, "Not authenticated"));
    }
}
