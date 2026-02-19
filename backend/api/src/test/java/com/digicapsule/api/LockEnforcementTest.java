package com.digicapsule.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.hamcrest.Matchers.*;

import com.digicapsule.api.controllers.dto.CreateCapsuleRequest;
import com.digicapsule.api.controllers.dto.CreateUnlockLinkResponse;
import com.digicapsule.api.domain.Capsule;
import com.digicapsule.api.domain.User;
import com.digicapsule.api.repositories.CapsuleRepository;
import com.digicapsule.api.repositories.UserRepository;
import com.digicapsule.api.services.JwtService;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.Cookie;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
public class LockEnforcementTest {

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

    private User testUser;
    private Cookie authCookie;

    @BeforeEach
    void setUp() {
        capsuleRepository.deleteAll();
        userRepository.deleteAll();

        // Create user
        testUser = User.builder()
                .email("locktest@example.com")
                .passwordHash(passwordEncoder.encode("password"))
                .build();
        testUser = userRepository.save(testUser);

        // Create auth token
        String token = jwtService.generateToken(testUser);
        authCookie = new Cookie("dc_access", token);
    }

    @Test
    void testOwnerSeesRedactedContentIfLocked() throws Exception {
        // Create Locked Capsule (Future)
        CreateCapsuleRequest request = new CreateCapsuleRequest(
                "Locked Secret",
                "This should be hidden",
                OffsetDateTime.now().plusHours(1));

        MvcResult createResult = mockMvc.perform(post("/api/v1/capsules")
                .cookie(authCookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn();

        String responseBody = createResult.getResponse().getContentAsString();
        // Extract ID (naive parse or use object mapper)
        String idInfo = responseBody.split("\"id\":\"")[1].split("\"")[0];

        // Attempt View
        mockMvc.perform(get("/api/v1/capsules/" + idInfo)
                .cookie(authCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title", is("Locked Secret")))
                .andExpect(jsonPath("$.bodyText", containsString("[LOCKED]")))
                .andExpect(jsonPath("$.attachments", hasSize(0)));
    }

    @Test
    void testPublicUnlockForbiddenIfLocked() throws Exception {
        // 1. Create Locked Capsule
        CreateCapsuleRequest request = new CreateCapsuleRequest(
                "Locked Public",
                "Hidden Publicly",
                OffsetDateTime.now().plusHours(1));

        MvcResult createResult = mockMvc.perform(post("/api/v1/capsules")
                .cookie(authCookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn();

        String responseStr = createResult.getResponse().getContentAsString();
        // Simple extraction for test speed
        com.fasterxml.jackson.databind.JsonNode json = objectMapper.readTree(responseStr);
        String capsuleId = json.get("id").asText();

        // 2. Create Unlock Link
        // Need DTO
        String linkReq = "{\"recipientEmail\": \"friend@example.com\", \"ttlHours\": 24}";

        MvcResult linkResult = mockMvc.perform(post("/api/v1/capsules/" + capsuleId + "/unlock-link")
                .cookie(authCookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content(linkReq))
                .andExpect(status().isOk())
                .andReturn();

        // Extract token from URL in response
        // "url": "http://.../unlock?token=XYZ"
        String linkJson = linkResult.getResponse().getContentAsString();
        String url = objectMapper.readTree(linkJson).get("url").asText();
        String token = url.split("token=")[1];

        // 3. Attempt Unlock
        mockMvc.perform(get("/api/v1/unlock")
                .param("token", token))
                .andExpect(status().isForbidden())
                .andExpect(content().string(containsString("Capsule is locked")));
    }

    @Test
    void testOwnerSeesContentIfUnlocked() throws Exception {
        // Create Capsule initially in future (to pass validation)
        CreateCapsuleRequest request = new CreateCapsuleRequest(
                "Unlocked Secret",
                "This is visible",
                OffsetDateTime.now().plusHours(1));

        MvcResult createResult = mockMvc.perform(post("/api/v1/capsules")
                .cookie(authCookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn();

        String responseStr = createResult.getResponse().getContentAsString();
        String capsuleIdStr = objectMapper.readTree(responseStr).get("id").asText();
        java.util.UUID capsuleId = java.util.UUID.fromString(capsuleIdStr);

        // Manually update in DB to be in the past (Unlocked)
        Capsule capsule = capsuleRepository.findById(capsuleId).orElseThrow();
        capsule.setUnlockAtUtc(OffsetDateTime.now().minusMinutes(1));
        capsuleRepository.save(capsule);

        // Attempt View
        mockMvc.perform(get("/api/v1/capsules/" + capsuleId)
                .cookie(authCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title", is("Unlocked Secret")))
                .andExpect(jsonPath("$.bodyText", is("This is visible")));
    }
}
