package com.digicapsule.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.digicapsule.api.controllers.dto.AuthResponse;
import com.digicapsule.api.controllers.dto.CreateCapsuleRequest;
import com.digicapsule.api.controllers.dto.CapsuleResponse;
import com.digicapsule.api.controllers.dto.CreateUnlockLinkRequest;
import com.digicapsule.api.controllers.dto.CreateUnlockLinkResponse;
import com.digicapsule.api.controllers.dto.DeliveryDto;
import com.digicapsule.api.controllers.dto.RevokeLinkRequest;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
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
public class RevocationIntegrationTest {

        @Autowired
        private MockMvc mockMvc;

        @Autowired
        private ObjectMapper objectMapper;

        @Autowired
        private com.digicapsule.api.services.JwtService jwtService;

        @Autowired
        private com.digicapsule.api.repositories.UserRepository userRepository;

        @Autowired
        private com.digicapsule.api.repositories.CapsuleRepository capsuleRepository;

        // getAccessToken helper removed

        @Test
        void shouldRevokeLink() throws Exception {
                // 1. Setup User and Capsule
                com.digicapsule.api.domain.User user = com.digicapsule.api.domain.User.builder()
                                .email("revoke@test.com")
                                .passwordHash("hashed")
                                .createdAt(OffsetDateTime.now())
                                .build();
                user = userRepository.save(user);
                String token = jwtService.generateToken(user);

                com.digicapsule.api.domain.Capsule capsule = com.digicapsule.api.domain.Capsule.builder()
                                .user(user)
                                .title("Revoke Capsule")
                                .bodyText("Body")
                                .unlockAtUtc(OffsetDateTime.now().plusHours(1))
                                .createdAt(OffsetDateTime.now())
                                .build();
                capsule = capsuleRepository.save(capsule);
                UUID capsuleId = capsule.getId();

                CreateUnlockLinkRequest linkRequest = CreateUnlockLinkRequest.builder().recipientEmail("r@test.com")
                                .build();
                String linkJson = mockMvc.perform(post("/api/v1/capsules/" + capsuleId + "/unlock-link")
                                .cookie(new jakarta.servlet.http.Cookie("dc_access", token))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(linkRequest)))
                                .andExpect(status().isOk())
                                .andReturn().getResponse().getContentAsString();

                CreateUnlockLinkResponse linkResp = objectMapper.readValue(linkJson, CreateUnlockLinkResponse.class);
                String unlockToken = linkResp.getUrl().split("token=")[1];

                // 2. List Links
                String listJson = mockMvc.perform(get("/api/v1/capsules/" + capsuleId + "/unlock-links")
                                .cookie(new jakarta.servlet.http.Cookie("dc_access", token)))
                                .andExpect(status().isOk())
                                .andReturn().getResponse().getContentAsString();

                List<DeliveryDto> links = objectMapper.readValue(listJson, new TypeReference<List<DeliveryDto>>() {
                });
                UUID deliveryId = links.get(0).getId();

                // 3. Revoke
                RevokeLinkRequest revokeRequest = RevokeLinkRequest.builder().reason("Changed mind").build();
                mockMvc.perform(post("/api/v1/capsules/" + capsuleId + "/unlock-links/" + deliveryId + "/revoke")
                                .cookie(new jakarta.servlet.http.Cookie("dc_access", token))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(revokeRequest)))
                                .andExpect(status().isOk());

                // 4. Try Redeem -> 410
                mockMvc.perform(get("/api/v1/unlock")
                                .param("token", unlockToken))
                                .andExpect(status().isGone());
        }
}
