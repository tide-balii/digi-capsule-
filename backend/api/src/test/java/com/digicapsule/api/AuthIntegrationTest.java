package com.digicapsule.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.hamcrest.Matchers.*;

import com.digicapsule.api.controllers.dto.LoginRequest;
import com.digicapsule.api.domain.User;
import com.digicapsule.api.repositories.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
public class AuthIntegrationTest {

        @Autowired
        private MockMvc mockMvc;

        @Autowired
        private UserRepository userRepository;

        @Autowired
        private PasswordEncoder passwordEncoder;

        @Autowired
        private ObjectMapper objectMapper;

        @BeforeEach
        void setUp() {
                userRepository.deleteAll();
                User user = User.builder()
                                .email("auth@example.com")
                                .passwordHash(passwordEncoder.encode("password123"))
                                .build();
                userRepository.save(user);
        }

        @Test
        void testLoginSuccess() throws Exception {
                LoginRequest login = new LoginRequest("auth@example.com", "password123");

                mockMvc.perform(post("/api/v1/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(login)))
                                .andExpect(status().isOk())
                                .andExpect(cookie().exists("dc_access"))
                                .andExpect(jsonPath("$.ok", is(true)));
        }

        @Test
        void testLoginFailureReturns401() throws Exception {
                LoginRequest login = new LoginRequest("auth@example.com", "wrongpassword");

                mockMvc.perform(post("/api/v1/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(login)))
                                .andExpect(status().isUnauthorized())
                                .andExpect(jsonPath("$.ok", is(false)))
                                .andExpect(jsonPath("$.error", is("Bad credentials")));
        }

        @Test
        void testLoginIgnoresStaleCookie() throws Exception {
                // Send a garbage cookie with the login request
                // The filter should skip auth checks for /auth/login so this shouldn't cause
                // 403/500
                LoginRequest login = new LoginRequest("auth@example.com", "password123");

                mockMvc.perform(post("/api/v1/auth/login")
                                .cookie(new jakarta.servlet.http.Cookie("dc_access", "stale.garbage.token"))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(login)))
                                .andExpect(status().isOk())
                                .andExpect(cookie().exists("dc_access")) // Should set a new valid cookie
                                .andExpect(jsonPath("$.ok", is(true)));
        }
}
