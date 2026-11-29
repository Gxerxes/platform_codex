package com.palette.bff.observability;

import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

import org.springframework.stereotype.Component;

@Component
public class SensitiveDataMasker {

    private static final Set<String> SENSITIVE_NAMES = Set.of(
            "authorization", "cookie", "set-cookie", "x-api-key",
            "access_token", "refresh_token", "id_token", "password", "secret", "csrf"
    );

    private static final Pattern TOKEN_PATTERN = Pattern.compile(
            "(?i)(bearer\\s+[A-Za-z0-9._~+/=-]+)");

    public String maskHeader(String name, String value) {
        if (SENSITIVE_NAMES.contains(name.toLowerCase(Locale.ROOT))) {
            return "***";
        }
        return value;
    }

    public String maskText(String text) {
        if (text == null) {
            return null;
        }
        return TOKEN_PATTERN.matcher(text).replaceAll("Bearer ***");
    }
}
