package com.palette.bff.security;

import java.util.ArrayList;
import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "palette.logout")
public record LogoutProperties(
        boolean oidcEnabled,
        String endSessionUri,
        List<String> allowedPostLogoutRedirectUris
) {
    public LogoutProperties {
        allowedPostLogoutRedirectUris = allowedPostLogoutRedirectUris == null
                ? new ArrayList<>()
                : new ArrayList<>(allowedPostLogoutRedirectUris);
    }
}
