package com.digicapsule.api.services;

import com.digicapsule.api.controllers.dto.AuthResponse;
import com.digicapsule.api.controllers.dto.LoginRequest;
import com.digicapsule.api.controllers.dto.RegisterRequest;
import com.digicapsule.api.domain.User;
import com.digicapsule.api.repositories.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@lombok.extern.slf4j.Slf4j
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;

    public AuthResponse register(RegisterRequest request) {
        String normalizedEmail = request.getEmail().toLowerCase().trim();
        log.info("Registering email: {}", normalizedEmail);

        if (userRepository.findByEmail(normalizedEmail).isPresent()) {
            log.warn("Email already in use: {}", normalizedEmail);
            throw new IllegalArgumentException("Email already in use");
        }

        String encodedPassword = passwordEncoder.encode(request.getPassword());

        var user = User.builder()
                .email(normalizedEmail)
                .passwordHash(encodedPassword)
                .build();

        userRepository.save(user);
        log.info("User registered: {}", user.getId());
        var jwtToken = jwtService.generateToken(user);
        return new AuthResponse(jwtToken);
    }

    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = request.getEmail().toLowerCase().trim();
        log.info("Attempting login for: {}", normalizedEmail);

        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            normalizedEmail,
                            request.getPassword()));
            log.info("Login successful for: {}", normalizedEmail);
        } catch (Exception e) {
            log.warn("Login failed for: {} with {}", normalizedEmail, e.getMessage());
            throw e;
        }

        var user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow();

        var jwtToken = jwtService.generateToken(user);
        return new AuthResponse(jwtToken);
    }
}
