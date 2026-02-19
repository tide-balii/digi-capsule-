package com.digicapsule.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.digicapsule.api.controllers.dto.CreateCapsuleRequest;
import com.digicapsule.api.domain.Capsule;
import com.digicapsule.api.domain.User;
import com.digicapsule.api.repositories.CapsuleRepository;
import com.digicapsule.api.repositories.UserRepository;
import com.digicapsule.api.services.JwtService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.OffsetDateTime;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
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
public class CapsuleIntegrationTest {

        @Autowired
        private MockMvc mockMvc;

        @Autowired
        private UserRepository userRepository;

        @Autowired
        private CapsuleRepository capsuleRepository;

        @Autowired
        private PasswordEncoder passwordEncoder;

        @Autowired
        private JwtService jwtService;

        @Autowired
        private ObjectMapper objectMapper;

        private User userA;
        private User userB;
        private String tokenA;
        private String tokenB;

        @BeforeEach
        void setUp() {
                capsuleRepository.deleteAll();
                userRepository.deleteAll();

                // Create User A
                userA = userRepository.save(User.builder()
                                .email("usera@example.com")
                                .passwordHash(passwordEncoder.encode("password"))
                                .build());
                tokenA = "Bearer " + jwtService.generateToken(userA);

                // Create User B
                userB = userRepository.save(User.builder()
                                .email("userb@example.com")
                                .passwordHash(passwordEncoder.encode("password"))
                                .build());
                tokenB = "Bearer " + jwtService.generateToken(userB);
        }

        @AfterEach
        void tearDown() {
                capsuleRepository.deleteAll();
                userRepository.deleteAll();
        }

        @Test
        void shouldCreateCapsule() throws Exception {
                CreateCapsuleRequest request = CreateCapsuleRequest.builder()
                                .title("My Future")
                                .bodyText("Secrets")
                                .unlockAtUtc(OffsetDateTime.now().plusDays(1))
                                .build();

                mockMvc.perform(post("/api/v1/capsules")
                                .cookie(new jakarta.servlet.http.Cookie("dc_access", jwtService.generateToken(userA)))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request)))
                                .andExpect(status().isCreated())
                                .andExpect(jsonPath("$.title").value("My Future"))
                                .andExpect(jsonPath("$.id").exists());
        }

        @Test
        void shouldNotCreateCapsuleInPast() throws Exception {
                CreateCapsuleRequest request = CreateCapsuleRequest.builder()
                                .title("Past Future")
                                .bodyText("Secrets")
                                .unlockAtUtc(OffsetDateTime.now().minusDays(1))
                                .build();

                mockMvc.perform(post("/api/v1/capsules")
                                .cookie(new jakarta.servlet.http.Cookie("dc_access", jwtService.generateToken(userA)))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request)))
                                .andExpect(status().isBadRequest());
        }

        @Test
        void shouldListOwnCapsules() throws Exception {
                Capsule capsule = capsuleRepository.save(Capsule.builder()
                                .user(userA)
                                .title("User A Capsule")
                                .bodyText("A Content")
                                .unlockAtUtc(OffsetDateTime.now().plusDays(1))
                                .build());

                // User A should see it
                mockMvc.perform(get("/api/v1/capsules")
                                .cookie(new jakarta.servlet.http.Cookie("dc_access", jwtService.generateToken(userA))))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.content[0].id").value(capsule.getId().toString()));

                // User B should allow list but it is empty
                mockMvc.perform(get("/api/v1/capsules")
                                .cookie(new jakarta.servlet.http.Cookie("dc_access", jwtService.generateToken(userB))))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.content").isEmpty());
        }

        @Test
        void shouldGetOwnCapsuleDetail() throws Exception {
                Capsule capsule = capsuleRepository.save(Capsule.builder()
                                .user(userA)
                                .title("User A Capsule")
                                .bodyText("A Content")
                                .unlockAtUtc(OffsetDateTime.now().plusDays(1))
                                .build());

                mockMvc.perform(get("/api/v1/capsules/" + capsule.getId())
                                .cookie(new jakarta.servlet.http.Cookie("dc_access", jwtService.generateToken(userA))))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.title").value("User A Capsule"));
        }

        @Test
        void shouldNotGetOtherUserCapsule() throws Exception {
                Capsule capsule = capsuleRepository.save(Capsule.builder()
                                .user(userA)
                                .title("User A Capsule")
                                .bodyText("A Content")
                                .unlockAtUtc(OffsetDateTime.now().plusDays(1))
                                .build());

                // User B tries to access User A's capsule
                mockMvc.perform(get("/api/v1/capsules/" + capsule.getId())
                                .cookie(new jakarta.servlet.http.Cookie("dc_access", jwtService.generateToken(userB))))
                                .andExpect(status().isNotFound());
        }
}
