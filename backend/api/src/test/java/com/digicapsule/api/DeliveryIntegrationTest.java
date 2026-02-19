package com.digicapsule.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.digicapsule.api.controllers.dto.CreateUnlockLinkRequest;
import com.digicapsule.api.controllers.dto.CreateUnlockLinkResponse;
import com.digicapsule.api.domain.Capsule;
import com.digicapsule.api.domain.User;
import com.digicapsule.api.repositories.CapsuleRepository;
import com.digicapsule.api.repositories.DeliveryRepository;
import com.digicapsule.api.repositories.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.OffsetDateTime;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = "app.rate-limit.enabled=false")
@Transactional
@ActiveProfiles("dev")
public class DeliveryIntegrationTest {

        @Autowired
        private MockMvc mockMvc;

        @Autowired
        private UserRepository userRepository;

        @Autowired
        private CapsuleRepository capsuleRepository;

        @Autowired
        private DeliveryRepository deliveryRepository;

        @Autowired
        private ObjectMapper objectMapper;

        private User owner;
        private User otherUser;
        private Capsule capsule;

        @Autowired
        private com.digicapsule.api.services.JwtService jwtService;

        @Autowired
        private org.springframework.security.crypto.password.PasswordEncoder passwordEncoder;

        @BeforeEach
        void setUp() {
                deliveryRepository.deleteAll();
                capsuleRepository.deleteAll();
                userRepository.deleteAll();

                // Create Owner
                owner = User.builder()
                                .email("owner@example.com")
                                .passwordHash(passwordEncoder.encode("password"))
                                .createdAt(OffsetDateTime.now())
                                .build();
                userRepository.save(owner);

                // Create Other User
                otherUser = User.builder()
                                .email("other@example.com")
                                .passwordHash(passwordEncoder.encode("password"))
                                .createdAt(OffsetDateTime.now())
                                .build();
                userRepository.save(otherUser);

                // Create Capsule
                capsule = Capsule.builder()
                                .user(owner)
                                .title("Test Capsule")
                                .bodyText("Secret Content")
                                .unlockAtUtc(OffsetDateTime.now().minusMinutes(1))
                                .createdAt(OffsetDateTime.now())
                                .build();
                capsuleRepository.save(capsule);
        }

        @Test
        void shouldCreateUnlockLinkAndRedeemOnce() throws Exception {
                // 1. Create Unlock Link
                CreateUnlockLinkRequest request = new CreateUnlockLinkRequest();
                request.setRecipientEmail("friend@example.com");
                request.setTtlHours(24);

                MvcResult createResult = mockMvc.perform(post("/api/v1/capsules/" + capsule.getId() + "/unlock-link")
                                .cookie(new jakarta.servlet.http.Cookie("dc_access", jwtService.generateToken(owner)))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request)))
                                .andExpect(status().isOk())
                                .andReturn();

                CreateUnlockLinkResponse response = objectMapper.readValue(
                                createResult.getResponse().getContentAsString(), CreateUnlockLinkResponse.class);

                assertThat(response.getUrl()).contains("/unlock?token=");
                String token = response.getUrl().split("token=")[1];

                // 2. Redeem Token (Public)
                mockMvc.perform(get("/api/v1/unlock")
                                .param("token", token))
                                .andExpect(status().isOk());

                // 3. Redeem Again (Should Fail - 410 Gone)
                mockMvc.perform(get("/api/v1/unlock")
                                .param("token", token))
                                .andExpect(status().isGone());
        }

        @Test
        void shouldNotAllowNonOwnerToCreateLink() throws Exception {
                CreateUnlockLinkRequest request = new CreateUnlockLinkRequest();

                mockMvc.perform(post("/api/v1/capsules/" + capsule.getId() + "/unlock-link")
                                .cookie(new jakarta.servlet.http.Cookie("dc_access",
                                                jwtService.generateToken(otherUser)))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request)))
                                .andExpect(status().isNotFound());
        }

        @Test
        void shouldReturn404ForInvalidToken() throws Exception {
                mockMvc.perform(get("/api/v1/unlock")
                                .param("token", "invalid_token_string"))
                                .andExpect(status().isNotFound());
        }
}
