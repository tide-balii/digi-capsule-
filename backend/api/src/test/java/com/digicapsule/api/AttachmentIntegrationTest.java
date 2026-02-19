package com.digicapsule.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import com.digicapsule.api.controllers.dto.AuthResponse;
import com.digicapsule.api.controllers.dto.CreateCapsuleRequest;
import com.digicapsule.api.controllers.dto.PresignUploadRequest;
import com.digicapsule.api.controllers.dto.RegisterRequest;
import com.digicapsule.api.domain.Capsule;
import com.digicapsule.api.repositories.CapsuleRepository;
import com.digicapsule.api.repositories.UserRepository;
import com.digicapsule.api.repositories.AttachmentRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.OffsetDateTime;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
class AttachmentIntegrationTest {

        @Autowired
        private MockMvc mockMvc;

        @Autowired
        private ObjectMapper objectMapper;

        @Autowired
        private com.digicapsule.api.services.JwtService jwtService;

        @Autowired
        private UserRepository userRepository;

        @Autowired
        private CapsuleRepository capsuleRepository;

        @Autowired
        private AttachmentRepository attachmentRepository;

        private String token;
        private UUID capsuleId;

        @BeforeEach
        void setUp() throws Exception {
                attachmentRepository.deleteAll();
                capsuleRepository.deleteAll();
                userRepository.deleteAll();

                // 1. Create User & Token directly
                com.digicapsule.api.domain.User user = com.digicapsule.api.domain.User.builder()
                                .email("uploader@example.com")
                                .passwordHash("hashed")
                                .createdAt(OffsetDateTime.now())
                                .build();
                user = userRepository.save(user); // Save first
                token = jwtService.generateToken(user);

                // 2. Create Capsule directly
                Capsule capsule = Capsule.builder()
                                .user(user)
                                .title("Upload Capsule")
                                .bodyText("Text")
                                .unlockAtUtc(OffsetDateTime.now().plusDays(1))
                                .createdAt(OffsetDateTime.now())
                                .build();
                capsule = capsuleRepository.save(capsule);
                capsuleId = capsule.getId();
        }

        @Test
        void shouldPresignUploadForOwner() throws Exception {
                PresignUploadRequest request = PresignUploadRequest.builder()
                                .filename("test.jpg")
                                .mimeType("image/jpeg")
                                .sizeBytes(5000L)
                                .build();

                mockMvc.perform(post("/api/v1/capsules/" + capsuleId + "/attachments/presign-upload")
                                .cookie(new jakarta.servlet.http.Cookie("dc_access", token))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request)))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.uploadUrl").isNotEmpty())
                                .andExpect(jsonPath("$.attachmentId").isNotEmpty());
        }

        @Test
        void shouldFailForNonOwner() throws Exception {
                // Register User B via Repo
                com.digicapsule.api.domain.User userB = com.digicapsule.api.domain.User.builder()
                                .email("b@test.com")
                                .passwordHash("hashed")
                                .createdAt(OffsetDateTime.now())
                                .build();
                userB = userRepository.save(userB);
                String tokenB = jwtService.generateToken(userB);

                PresignUploadRequest request = PresignUploadRequest.builder()
                                .filename("hacker.jpg")
                                .mimeType("image/jpeg")
                                .sizeBytes(5000L)
                                .build();

                mockMvc.perform(post("/api/v1/capsules/" + capsuleId + "/attachments/presign-upload")
                                .cookie(new jakarta.servlet.http.Cookie("dc_access", tokenB))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request)))
                                .andExpect(status().isNotFound()); // Or 403 depending on impl
        }

        @Test
        void shouldFailForInvalidMime() throws Exception {
                PresignUploadRequest request = PresignUploadRequest.builder()
                                .filename("test.exe")
                                .mimeType("application/x-msdownload")
                                .sizeBytes(5000L)
                                .build();

                mockMvc.perform(post("/api/v1/capsules/" + capsuleId + "/attachments/presign-upload")
                                .cookie(new jakarta.servlet.http.Cookie("dc_access", token))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request)))
                                .andExpect(status().isBadRequest());
        }

        @Test
        void shouldFailForLargeFile() throws Exception {
                PresignUploadRequest request = PresignUploadRequest.builder()
                                .filename("huge.zip")
                                .mimeType("application/zip")
                                .sizeBytes(100_000_001L) // > 100MB
                                .build();

                mockMvc.perform(post("/api/v1/capsules/" + capsuleId + "/attachments/presign-upload")
                                .cookie(new jakarta.servlet.http.Cookie("dc_access", token))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request)))
                                .andExpect(status().isBadRequest());
        }
}
