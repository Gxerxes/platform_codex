package com.palette.bff.security;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;

class PaletteLogoutSuccessHandlerTests {

    @Test
    void returnsLocalJsonWhenOidcLogoutIsDisabled() throws Exception {
        LogoutProperties properties = new LogoutProperties(false, "", List.of("http://localhost:3000"));
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        new PaletteLogoutSuccessHandler(properties).onLogoutSuccess(request, response, null);

        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(response.getContentAsString()).contains("logout");
    }

    @Test
    void redirectsOnlyToAllowedPostLogoutUri() throws Exception {
        LogoutProperties properties = new LogoutProperties(true,
                "http://localhost:8180/logout", List.of("http://localhost:3000"));
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setParameter("post_logout_redirect_uri", "https://evil.example");
        MockHttpServletResponse response = new MockHttpServletResponse();

        new PaletteLogoutSuccessHandler(properties).onLogoutSuccess(request, response, null);

        assertThat(response.getRedirectedUrl()).isNull();
        assertThat(response.getStatus()).isEqualTo(200);
    }

    @Test
    void redirectsToConfiguredWhitelistEntry() throws Exception {
        LogoutProperties properties = new LogoutProperties(true,
                "http://localhost:8180/logout", List.of("http://localhost:3000"));
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setParameter("post_logout_redirect_uri", "http://localhost:3000");
        MockHttpServletResponse response = new MockHttpServletResponse();

        new PaletteLogoutSuccessHandler(properties).onLogoutSuccess(request, response, null);

        assertThat(response.getRedirectedUrl()).isEqualTo("http://localhost:3000");
    }
}
