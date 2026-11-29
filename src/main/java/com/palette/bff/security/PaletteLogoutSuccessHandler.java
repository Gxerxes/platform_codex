package com.palette.bff.security;

import java.io.IOException;

import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.logout.LogoutSuccessHandler;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

public class PaletteLogoutSuccessHandler implements LogoutSuccessHandler {

    private final LogoutProperties properties;

    public PaletteLogoutSuccessHandler(LogoutProperties properties) {
        this.properties = properties;
    }

    @Override
    public void onLogoutSuccess(HttpServletRequest request, HttpServletResponse response,
                                Authentication authentication) throws IOException {
        String postLogout = request.getParameter("post_logout_redirect_uri");
        if (properties.oidcEnabled()
                && postLogout != null
                && properties.allowedPostLogoutRedirectUris().contains(postLogout)) {
            response.sendRedirect(postLogout);
            return;
        }

        response.setStatus(HttpServletResponse.SC_OK);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write("{\"logout\":true,\"oidcLogout\":"
                + Boolean.TRUE.equals(request.getAttribute("palette.oidcLogout")) + "}");
    }
}
