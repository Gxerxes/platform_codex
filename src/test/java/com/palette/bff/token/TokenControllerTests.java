package com.palette.bff.token;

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
class TokenControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void unauthenticatedStatusRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/auth/tokens/status"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "palette.user")
    void authenticatedStatusDoesNotExposeTokenValues() throws Exception {
        mockMvc.perform(get("/api/auth/tokens/status").param("registrationId", "keycloak"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hasAccessToken").value(false))
                .andExpect(jsonPath("$.hasRefreshToken").value(false))
                .andExpect(jsonPath("$.refreshRequired").value(true))
                .andExpect(jsonPath("$.accessToken").doesNotExist())
                .andExpect(jsonPath("$.refreshToken").doesNotExist());
    }
}
