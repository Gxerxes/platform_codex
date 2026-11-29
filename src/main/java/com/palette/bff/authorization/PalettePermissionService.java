package com.palette.bff.authorization;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Component;

@Component("permissionService")
public class PalettePermissionService {

    private final AuthorizationProperties properties;

    public PalettePermissionService(AuthorizationProperties properties) {
        this.properties = properties;
    }

    public boolean hasPermission(Authentication authentication, String permission) {
        if (authentication == null || !authentication.isAuthenticated()
                || permission == null || permission.isBlank()) {
            return false;
        }

        Set<String> granted = new LinkedHashSet<>();
        Collection<? extends GrantedAuthority> authorities = authentication.getAuthorities();
        for (GrantedAuthority authority : authorities) {
            String role = authority.getAuthority();
            granted.addAll(properties.rolePermissions().getOrDefault(role, Set.of()));
            String bareRole = role.startsWith("ROLE_") ? role.substring("ROLE_".length()) : role;
            granted.addAll(properties.rolePermissions().getOrDefault("ROLE_" + bareRole, Set.of()));
        }

        return granted.contains(permission);
    }

    public boolean hasAnyRole(Authentication authentication, String... roles) {
        if (authentication == null) {
            return false;
        }
        Set<String> expected = Set.of(roles);
        return authentication.getAuthorities().stream()
                .map(authority -> authority.getAuthority())
                .anyMatch(expected::contains);
    }
}
