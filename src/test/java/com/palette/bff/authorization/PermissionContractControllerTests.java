package com.palette.bff.authorization;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class PermissionContractControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void unauthenticatedPermissionRequestReturns401() throws Exception {
        mockMvc.perform(get("/api/permissions/admin"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminPermissionRequestIsGranted() throws Exception {
        mockMvc.perform(get("/api/permissions/admin"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.granted").value(true));
    }

    @Test
    @WithMockUser(roles = "USER")
    void userPermissionRequestIsForbidden() throws Exception {
        mockMvc.perform(get("/api/permissions/admin"))
                .andExpect(status().isForbidden());
    }
}
