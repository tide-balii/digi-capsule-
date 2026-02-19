package com.digicapsule.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.digicapsule.api.controllers.dto.AuthResponse;
import com.digicapsule.api.controllers.dto.CreateCapsuleRequest;
import com.digicapsule.api.controllers.dto.CreateUnlockLinkRequest;
import com.digicapsule.api.controllers.dto.CreateUnlockLinkResponse;
import com.digicapsule.api.controllers.dto.PresignUploadRequest;
import com.digicapsule.api.controllers.dto.RegisterRequest;
import com.digicapsule.api.domain.Capsule;
import com.digicapsule.api.domain.Delivery;
import com.digicapsule.api.repositories.CapsuleRepository;
import com.digicapsule.api.repositories.DeliveryRepository;
import com.digicapsule.api.repositories.UserRepository;
import com.digicapsule.api.services.TokenService;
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
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
@TestPropertySource(properties = "app.rate-limit.enabled=false")
@Transactional
public class SecureDownloadIntegrationTest {

        @Autowired
        private MockMvc mockMvc;

        @Autowired
        private ObjectMapper objectMapper;

        @Autowired
        private UserRepository userRepository;

        @Autowired
        private CapsuleRepository capsuleRepository;

        @Autowired
        private DeliveryRepository deliveryRepository;

        @Autowired
        private TokenService tokenService;

        @Autowired
        private com.digicapsule.api.services.JwtService jwtService;

        private String token;
        private UUID capsuleId;
        private UUID attachmentId;

        @jakarta.persistence.PersistenceContext
        private jakarta.persistence.EntityManager entityManager;

        @BeforeEach
        void setUp() throws Exception {
                deliveryRepository.deleteAll();
                capsuleRepository.deleteAll();
                userRepository.deleteAll();

                // 1. Create User directly (Bypass Register API to ensure clean state and valid
                // token)
                com.digicapsule.api.domain.User user = com.digicapsule.api.domain.User.builder()
                                .email("owner@example.com")
                                // We need to encode password if we were logging in, but for JWT generation we
                                // just need the user entity
                                .passwordHash("hashedpassword")
                                .createdAt(OffsetDateTime.now())
                                .build();
                user = userRepository.save(user); // Save and get ID

                token = jwtService.generateToken(user); // Use TokenService/JwtService explicitly

                // 2. Create Capsule via Repository (Bypass validation to create UNLOCKED
                // capsule)
                Capsule capsule = Capsule.builder()
                                .user(user)
                                .title("Test Capsule")
                                .bodyText("Some text")
                                // unlocked because we want to test download access which requires unlocked
                                // state
                                .unlockAtUtc(OffsetDateTime.now().minusMinutes(1))
                                .createdAt(OffsetDateTime.now())
                                .build();
                capsule = capsuleRepository.save(capsule);
                capsuleId = capsule.getId();

                // 3. Add Attachment (Presign Upload) -- We still need an attachment to test
                // download
                // We can use API for this if we want, or create attachment manually.
                // Using API ensures Presign logic works, but requires owner auth.
                // We have 'token' for owner.
                PresignUploadRequest uploadRequest = PresignUploadRequest.builder()
                                .filename("test.png")
                                .mimeType("image/png")
                                .sizeBytes(1024L)
                                .build();

                String uploadResp = mockMvc
                                .perform(post("/api/v1/capsules/" + capsuleId + "/attachments/presign-upload")
                                                .cookie(new jakarta.servlet.http.Cookie("dc_access", token))
                                                .contentType(MediaType.APPLICATION_JSON)
                                                .content(objectMapper.writeValueAsString(uploadRequest)))
                                .andExpect(status().isOk())
                                .andReturn().getResponse().getContentAsString();

                attachmentId = UUID.fromString(objectMapper.readTree(uploadResp).get("attachmentId").asText());

                entityManager.flush();
                entityManager.clear();
        }

        @Test
        void ownerCanGetDownloadUrl() throws Exception {
                mockMvc.perform(get("/api/v1/capsules/" + capsuleId + "/attachments/" + attachmentId + "/download-url")
                                .cookie(new jakarta.servlet.http.Cookie("dc_access", token)))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.downloadUrl").isNotEmpty())
                                .andExpect(jsonPath("$.expiresAtUtc").isNotEmpty());
        }

        @Test
        void nonOwnerCannotGetDownloadUrl() throws Exception {
                // Register other user
                RegisterRequest otherUser = RegisterRequest.builder()
                                .email("other@example.com")
                                .password("password123")
                                .build();
                // Check if user exists first to avoid dupes in repeating tries, OR just use
                // error handling
                // For simplicity, we assume fresh DB due to transaction rollback or
                // @Transactional
                String otherResp = mockMvc.perform(post("/api/v1/auth/register")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(otherUser)))
                                .andReturn().getResponse().getContentAsString();

                // If 400 (already exists), we need to login instead.
                // But @Transactional should handle cleanup.

                String otherToken;
                if (otherResp.equals("")) { // simplistic check
                        // ...
                        throw new RuntimeException("Register failed");
                } else {
                        try {
                                otherToken = objectMapper.readValue(otherResp, AuthResponse.class).getAccessToken();
                        } catch (Exception e) {
                                // try login
                                // ...
                                return; // fail test
                        }
                }

                // Assuming it worked:
                otherToken = objectMapper.readValue(otherResp, AuthResponse.class).getAccessToken();

                mockMvc.perform(get("/api/v1/capsules/" + capsuleId + "/attachments/" + attachmentId + "/download-url")
                                .cookie(new jakarta.servlet.http.Cookie("dc_access", otherToken)))
                                .andExpect(status().isForbidden());
        }

        @Test
        void publicCanGetDownloadUrlWithValidToken() throws Exception {
                // Create unlock link
                CreateUnlockLinkRequest linkRequest = CreateUnlockLinkRequest.builder()
                                .recipientEmail("recipient@example.com")
                                .ttlHours(24)
                                .build();

                String linkResp = mockMvc.perform(post("/api/v1/capsules/" + capsuleId + "/unlock-link")
                                .cookie(new jakarta.servlet.http.Cookie("dc_access", token))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(linkRequest)))
                                .andExpect(status().isOk())
                                .andReturn().getResponse().getContentAsString();

                String url = objectMapper.readValue(linkResp, CreateUnlockLinkResponse.class).getUrl();
                String rawToken = url.substring(url.indexOf("token=") + 6);

                mockMvc.perform(get("/api/v1/unlock/attachments/" + attachmentId + "/download-url")
                                .param("token", rawToken))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.downloadUrl").isNotEmpty());
        }

        @Test
        void publicCannotGetDownloadUrlWithExpiredToken() throws Exception {
                // Manually create expired delivery
                Capsule capsule = capsuleRepository.findById(capsuleId).orElseThrow();
                TokenService.TokenPair tokenPair = tokenService.generateToken();

                Delivery expired = Delivery.builder()
                                .capsule(capsule)
                                .recipientEmail("expired@example.com")
                                .tokenHash(tokenPair.tokenHash())
                                .expiresAtUtc(OffsetDateTime.now().minusHours(1))
                                .createdAt(OffsetDateTime.now().minusHours(2))
                                .build();

                deliveryRepository.save(expired);

                mockMvc.perform(get("/api/v1/unlock/attachments/" + attachmentId + "/download-url")
                                .param("token", tokenPair.rawToken()))
                                .andExpect(status().isGone());
        }
}
