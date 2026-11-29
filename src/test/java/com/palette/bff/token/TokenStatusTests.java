package com.palette.bff.token;

import java.time.Instant;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TokenStatusTests {

    @Test
    void containsOnlyLifecycleMetadata() {
        TokenStatus status = new TokenStatus(true, true, false, false,
                Instant.parse("2026-11-29T12:00:00Z"), "keycloak");

        assertThat(status.registrationId()).isEqualTo("keycloak");
        assertThat(status.accessTokenExpiresAt()).isNotNull();
        assertThat(status).hasOnlyFields(
                "hasAccessToken", "hasRefreshToken", "accessTokenExpired",
                "refreshRequired", "accessTokenExpiresAt", "registrationId");
    }
}
