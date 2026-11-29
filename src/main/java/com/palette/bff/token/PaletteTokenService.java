package com.palette.bff.token;

import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;

import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.core.OAuth2RefreshToken;
import org.springframework.stereotype.Service;

@Service
public class PaletteTokenService {

    private final Optional<OAuth2AuthorizedClientService> authorizedClientService;
    private final TokenProperties properties;
    private final Clock clock;
    private final ConcurrentHashMap<String, ReentrantLock> refreshLocks = new ConcurrentHashMap<>();

    public PaletteTokenService(java.util.Optional<OAuth2AuthorizedClientService> authorizedClientService,
                               TokenProperties properties) {
        this.authorizedClientService = authorizedClientService;
        this.properties = properties;
        this.clock = Clock.systemUTC();
    }

    public Optional<OAuth2AuthorizedClient> findClient(Authentication authentication,
                                                         String registrationId) {
        if (authentication == null) {
            return Optional.empty();
        }
        return authorizedClientService.map(service -> service.loadAuthorizedClient(registrationId, authentication.getName()));
    }

    public TokenStatus status(OAuth2AuthorizedClient client, String registrationId) {
        if (client == null) {
            return new TokenStatus(false, false, true, true, null, registrationId);
        }

        OAuth2AccessToken accessToken = client.getAccessToken();
        OAuth2RefreshToken refreshToken = client.getRefreshToken();
        Instant expiresAt = accessToken.getExpiresAt();
        boolean expired = expiresAt == null || !expiresAt.isAfter(nowPlusSkew());

        return new TokenStatus(
                accessToken != null,
                refreshToken != null,
                expired,
                expired && refreshToken != null,
                expiresAt,
                registrationId
        );
    }

    public ReentrantLock refreshLock(String principalName) {
        return refreshLocks.computeIfAbsent(principalName, ignored -> new ReentrantLock(true));
    }

    public void removeRefreshLock(String principalName) {
        refreshLocks.remove(principalName);
    }

    private Instant nowPlusSkew() {
        return clock.instant().plusSeconds(properties.refreshSkewSeconds());
    }
}
