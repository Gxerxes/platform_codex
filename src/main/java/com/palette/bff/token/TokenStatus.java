package com.palette.bff.token;

import java.time.Instant;

public record TokenStatus(
        boolean hasAccessToken,
        boolean hasRefreshToken,
        boolean accessTokenExpired,
        boolean refreshRequired,
        Instant accessTokenExpiresAt,
        String registrationId
) {
}
