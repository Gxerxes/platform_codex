package com.palette.bff.observability;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SensitiveDataMaskerTests {

    private final SensitiveDataMasker masker = new SensitiveDataMasker();

    @Test
    void masksSensitiveHeaders() {
        assertThat(masker.maskHeader("Authorization", "Bearer secret-value")).isEqualTo("***");
        assertThat(masker.maskHeader("Cookie", "JSESSIONID=secret")).isEqualTo("***");
        assertThat(masker.maskHeader("Accept", "application/json")).isEqualTo("application/json");
    }

    @Test
    void masksBearerTokenInText() {
        assertThat(masker.maskText("Authorization: Bearer abc.def.123"))
                .contains("Bearer ***")
                .doesNotContain("abc.def.123");
    }
}
