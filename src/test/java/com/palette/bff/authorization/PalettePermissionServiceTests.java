package com.palette.bff.authorization;

import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import static org.assertj.core.api.Assertions.assertThat;

class PalettePermissionServiceTests {

    @Test
    void grantsPermissionMappedFromRole() {
        AuthorizationProperties properties = new AuthorizationProperties(Map.of(
                "ADMIN", Set.of("palette.admin.view")
        ));
        PalettePermissionService service = new PalettePermissionService(properties);
        var authentication = new UsernamePasswordAuthenticationToken(
                "palette.admin", null,
                List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));

        assertThat(service.hasPermission(authentication, "palette.admin.view")).isTrue();
        assertThat(service.hasPermission(authentication, "palette.system.delete")).isFalse();
    }

    @Test
    void userRoleDoesNotGrantAdminPermission() {
        AuthorizationProperties properties = new AuthorizationProperties(Map.of(
                "ADMIN", Set.of("palette.admin.view")
        ));
        PalettePermissionService service = new PalettePermissionService(properties);
        var authentication = new UsernamePasswordAuthenticationToken(
                "palette.user", null,
                List.of(new SimpleGrantedAuthority("ROLE_USER")));

        assertThat(service.hasPermission(authentication, "palette.admin.view")).isFalse();
    }
}
