package com.digicapsule.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.digicapsule.api.controllers.dto.AuthResponse;
import com.digicapsule.api.controllers.dto.CreateCapsuleRequest;
import com.digicapsule.api.controllers.dto.CapsuleResponse;
import com.digicapsule.api.controllers.dto.CreateUnlockLinkRequest;
import com.digicapsule.api.controllers.dto.CreateUnlockLinkResponse;
import com.digicapsule.api.domain.Delivery;
import com.digicapsule.api.domain.DeliveryAccessEvent;
import com.digicapsule.api.repositories.CapsuleRepository;
import com.digicapsule.api.repositories.DeliveryRepository;
import com.digicapsule.api.repositories.DeliveryAccessEventRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.OffsetDateTime;
import java.util.List;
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
public class DeliveryAuditIntegrationTest {

        @Autowired
        private MockMvc mockMvc;

        @Autowired
        private ObjectMapper objectMapper;

        @Autowired
        private DeliveryRepository deliveryRepository;

        @Autowired
        private DeliveryAccessEventRepository eventRepository;

        @Autowired
        private com.digicapsule.api.services.JwtService jwtService;

        @Autowired
        private com.digicapsule.api.repositories.UserRepository userRepository;

        @Autowired
        private com.digicapsule.api.repositories.CapsuleRepository capsuleRepository;

        // getAccessToken helper removed, using jwtService directly

        @Test
        void shouldLogAuditEvents() throws Exception {
                // 1. Setup User and Unlocked Capsule
                com.digicapsule.api.domain.User user = com.digicapsule.api.domain.User.builder()
                                .email("audit@test.com")
                                .passwordHash("hashed")
                                .createdAt(OffsetDateTime.now())
                                .build();
                user = userRepository.save(user);
                String token = jwtService.generateToken(user);

                com.digicapsule.api.domain.Capsule capsule = com.digicapsule.api.domain.Capsule.builder()
                                .user(user)
                                .title("Audit Capsule")
                                .bodyText("Audit Body")
                                .unlockAtUtc(OffsetDateTime.now().minusMinutes(1)) // Unlocked
                                .createdAt(OffsetDateTime.now())
                                .build();
                capsule = capsuleRepository.save(capsule);
                java.util.UUID capsuleId = capsule.getId();

                CreateUnlockLinkRequest linkRequest = CreateUnlockLinkRequest.builder()
                                .recipientEmail("friend@test.com")
                                .build();

                String linkJson = mockMvc.perform(post("/api/v1/capsules/" + capsuleId + "/unlock-link")
                                .cookie(new jakarta.servlet.http.Cookie("dc_access", token))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(linkRequest)))
                                .andExpect(status().isOk())
                                .andReturn().getResponse().getContentAsString();

                CreateUnlockLinkResponse linkResp = objectMapper.readValue(linkJson, CreateUnlockLinkResponse.class);
                String unlockToken = linkResp.getUrl().split("token=")[1];

                // Verify CREATED event
                List<DeliveryAccessEvent> events = eventRepository.findAll();
                assertThat(events).anyMatch(e -> e.getEventType().equals("CREATED"));

                // 2. Redeem (should create REDEEM_SUCCESS) - Note: depends on time config,
                // assuming future unlock time check workaround or mocked time isn't strict
                // here.
                // Wait, capsule unlock time is +1h, so redeem should fail with 403 Forbidden?
                // Ah, the logic in DeliveryService.redeemToken DOES NOT check capsule lock time
                // explicitly inside redeemToken method?
                // Let's check logic: mapToPublicResponse just maps it. The Capsule logic should
                // hide body/attachments if locked.
                // DeliveryService logic: checks revoked, expired, used.
                // So redeem works, but returned capsule might have null body if locked.
                // Let's proceed.

                mockMvc.perform(get("/api/v1/unlock")
                                .param("token", unlockToken))
                                .andExpect(status().isOk());

                // Verify DB state: usedAt should be set
                Delivery delivery = deliveryRepository.findByCapsuleId(capsuleId).get(0);
                assertThat(delivery.getUsedAt()).isNotNull();

                // Verify REDEEM_SUCCESS
                events = eventRepository.findAll();
                assertThat(events).anyMatch(e -> e.getEventType().equals("REDEEM_SUCCESS"));

                // 3. Redeem again (should create REDEEM_USED)
                mockMvc.perform(get("/api/v1/unlock")
                                .param("token", unlockToken))
                                .andExpect(status().isGone());

                events = eventRepository.findAll();
                assertThat(events).anyMatch(e -> e.getEventType().equals("REDEEM_USED"));
        }
}
