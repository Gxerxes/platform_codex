package com.palette.bff.token;

import jakarta.validation.constraints.Min;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "palette.token")
public record TokenProperties(
        @Min(0) long refreshSkewSeconds
) {
    public static final long DEFAULT_REFRESH_SKEW_SECONDS = 30;

    public TokenProperties {
        if (refreshSkewSeconds == 0) {
            refreshSkewSeconds = DEFAULT_REFRESH_SKEW_SECONDS;
        }
    }
}
