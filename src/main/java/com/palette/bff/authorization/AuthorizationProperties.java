package com.palette.bff.authorization;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "palette.authorization")
public record AuthorizationProperties(
        Map<String, Set<String>> rolePermissions
) {
    public AuthorizationProperties {
        rolePermissions = rolePermissions == null
                ? defaultPermissions()
                : normalized(rolePermissions);
    }

    private static Map<String, Set<String>> normalized(Map<String, Set<String>> source) {
        Map<String, Set<String>> normalized = new LinkedHashMap<>();
        source.forEach((role, permissions) -> normalized.put(
                normalizeRole(role),
                permissions == null ? Set.of() : new LinkedHashSet<>(permissions)));
        return normalized;
    }

    private static String normalizeRole(String role) {
        String value = role.trim();
        return value.startsWith("ROLE_") ? value : "ROLE_" + value;
    }

    private static Map<String, Set<String>> defaultPermissions() {
        Map<String, Set<String>> defaults = new LinkedHashMap<>();
        defaults.put("ROLE_ADMIN", Set.of("palette.admin.view"));
        defaults.put("ROLE_USER", Set.of("palette.session.view"));
        return defaults;
    }
}
