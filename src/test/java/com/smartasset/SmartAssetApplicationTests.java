package com.smartasset;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;
import java.util.Map;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class SmartAssetApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void demoLoginAndDashboardWork() throws Exception {
        String loginJson = objectMapper.writeValueAsString(Map.of(
                "email", "alex@smartasset.com",
                "password", "demo1234"
        ));

        MvcResult res = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.user.fullName").value("Alex Rivera"))
                .andReturn();

        String token = objectMapper.readTree(res.getResponse().getContentAsString()).get("token").asText();

        mockMvc.perform(get("/api/dashboard")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalAssets", greaterThanOrEqualTo(5)))
                .andExpect(jsonPath("$.alerts", not(empty())));
    }

    @Test
    void fullAssetWarrantyDocumentClaimAndMaintenanceWorkflowWithIsolation() throws Exception {
        // 1. Register User 1
        String reg1 = objectMapper.writeValueAsString(Map.of(
                "fullName", "Test User One",
                "email", "user1_" + System.currentTimeMillis() + "@test.com",
                "password", "secret123"
        ));
        MvcResult r1 = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(reg1))
                .andExpect(status().isOk())
                .andReturn();
        String token1 = objectMapper.readTree(r1.getResponse().getContentAsString()).get("token").asText();

        // 2. Register User 2 (to verify account privacy isolation)
        String reg2 = objectMapper.writeValueAsString(Map.of(
                "fullName", "Test User Two",
                "email", "user2_" + System.currentTimeMillis() + "@test.com",
                "password", "secret123"
        ));
        MvcResult r2 = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(reg2))
                .andExpect(status().isOk())
                .andReturn();
        String token2 = objectMapper.readTree(r2.getResponse().getContentAsString()).get("token").asText();

        // 3. Create Asset for User 1
        String assetPayload = objectMapper.writeValueAsString(Map.of(
                "name", "Honda CB350",
                "category", "Vehicle",
                "brand", "Honda",
                "serialNumber", "HD-998877",
                "purchaseDate", LocalDate.now().minusMonths(2).toString(),
                "purchasePrice", 3200.00,
                "warrantyDurationMonths", 24,
                "warrantyProvider", "Honda BigWing"
        ));
        MvcResult assetRes = mockMvc.perform(post("/api/assets")
                        .header("Authorization", "Bearer " + token1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(assetPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.warrantyStatus").value("ACTIVE"))
                .andExpect(jsonPath("$.remainingWarrantyDays", greaterThan(600)))
                .andReturn();
        long assetId = objectMapper.readTree(assetRes.getResponse().getContentAsString()).get("id").asLong();

        // 4. Ensure User 2 CANNOT see or fetch User 1's asset
        mockMvc.perform(get("/api/assets/" + assetId)
                        .header("Authorization", "Bearer " + token2))
                .andExpect(status().isNotFound());

        // 5. Upload Purchase Bill Document
        MockMultipartFile billFile = new MockMultipartFile("file", "honda_bill.pdf", "application/pdf", "PDF-DATA".getBytes());
        mockMvc.perform(multipart("/api/documents/upload")
                        .file(billFile)
                        .param("assetId", String.valueOf(assetId))
                        .param("docType", "PURCHASE_BILL")
                        .header("Authorization", "Bearer " + token1))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.fileName").value("honda_bill.pdf"));

        // 6. File Warranty Claim
        String claimPayload = objectMapper.writeValueAsString(Map.of(
                "assetId", assetId,
                "issueDescription", "Speedometer sensor malfunction",
                "serviceCenter", "Honda Authorized Service"
        ));
        mockMvc.perform(post("/api/claims")
                        .header("Authorization", "Bearer " + token1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(claimPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("SUBMITTED"));

        // 7. Create Maintenance Schedule & Complete it
        String maintPayload = objectMapper.writeValueAsString(Map.of(
                "assetId", assetId,
                "taskName", "Engine Oil Replacement",
                "intervalDays", 90,
                "nextDueDate", LocalDate.now().toString(),
                "priority", "HIGH"
        ));
        MvcResult maintRes = mockMvc.perform(post("/api/maintenance")
                        .header("Authorization", "Bearer " + token1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(maintPayload))
                .andExpect(status().isCreated())
                .andReturn();
        long maintId = objectMapper.readTree(maintRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(post("/api/maintenance/" + maintId + "/complete")
                        .header("Authorization", "Bearer " + token1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cost\":45.0}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nextDueDate").value(LocalDate.now().plusDays(90).toString()));

        // Verify service record was automatically logged
        mockMvc.perform(get("/api/services?assetId=" + assetId)
                        .header("Authorization", "Bearer " + token1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].serviceType").value("PERIODIC_SERVICE"));
    }
}

