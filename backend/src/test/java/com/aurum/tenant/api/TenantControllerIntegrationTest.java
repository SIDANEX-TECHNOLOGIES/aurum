package com.aurum.tenant.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class TenantControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void getTenants_ShouldReturnSeededDemoTenant() throws Exception {
        mockMvc.perform(get("/api/v1/public/tenants")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.length()", greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.data[0].code").value("demo-jewellers"));
    }

    @Test
    void getTenantByCode_ShouldReturnTenantWhenFound() throws Exception {
        mockMvc.perform(get("/api/v1/public/tenants/demo-jewellers")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.code").value("demo-jewellers"))
                .andExpect(jsonPath("$.data.name").value("Demo Jewellers & Co"));
    }

    @Test
    void getTenantByCode_ShouldReturn404WhenNotFound() throws Exception {
        mockMvc.perform(get("/api/v1/public/tenants/non-existent-shop")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound());
    }
}
