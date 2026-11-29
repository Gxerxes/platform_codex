package com.palette.bff.token;

import java.time.Instant;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.core.OAuth2RefreshToken;

import static org.assertj.core.api.Assertions.assertThat;

class PaletteTokenServiceTests {

    private final PaletteTokenService service = new PaletteTokenService(
            Optional.empty(), new TokenProperties(30));

    @Test
    void reportsMissingClientWithoutExposingTokenValues() {
        TokenStatus status = service.status(null, "keycloak");

        assertThat(status.hasAccessToken()).isFalse();
        assertThat(status.hasRefreshToken()).isFalse();
        assertThat(status.accessTokenExpired()).isTrue();
        assertThat(status.refreshRequired()).isTrue();
    }

    @Test
    void reportsExpiringAccessTokenAsRefreshRequired() {
        OAuth2AuthorizedClient client = authorizedClient(
                Instant.now().plusSeconds(10), new OAuth2RefreshToken("refresh-value", Instant.now()));

        TokenStatus status = service.status(client, "keycloak");

        assertThat(status.hasAccessToken()).isTrue();
        assertThat(status.hasRefreshToken()).isTrue();
        assertThat(status.accessTokenExpired()).isTrue();
        assertThat(status.refreshRequired()).isTrue();
    }

    @Test
    void reportsMissingRefreshTokenWhenAccessTokenExpires() {
        OAuth2AuthorizedClient client = authorizedClient(
                Instant.now().minusSeconds(1), null);

        TokenStatus status = service.status(client, "keycloak");

        assertThat(status.hasRefreshToken()).isFalse();
        assertThat(status.refreshRequired()).isFalse();
    }

    @Test
    void usesIndependentRefreshLocksPerPrincipal() {
        var first = service.refreshLock("user-a");
        var second = service.refreshLock("user-b");

        assertThat(first).isNotSameAs(second);
        assertThat(service.refreshLock("user-a")).isSameAs(first);
    }

    private OAuth2AuthorizedClient authorizedClient(Instant expiresAt,
                                                     OAuth2RefreshToken refreshToken) {
        ClientRegistration registration = ClientRegistration
                .withRegistrationId("keycloak")
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .clientId("palette-bff-test")
                .authorizationUri("http://localhost/auth")
                .tokenUri("http://localhost/token")
                .redirectUri("http://localhost/login/oauth2/code/keycloak")
                .build();
        OAuth2AccessToken accessToken = new OAuth2AccessToken(
                OAuth2AccessToken.TokenType.BEARER, "access-value",
                Instant.now().minusSeconds(120), expiresAt);
        return new OAuth2AuthorizedClient(registration, "palette.user", accessToken, refreshToken);
    }
}
