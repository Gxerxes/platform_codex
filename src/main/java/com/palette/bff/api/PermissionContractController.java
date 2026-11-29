package com.palette.bff.api;

import java.util.Map;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/permissions")
public class PermissionContractController {

    @GetMapping("/admin")
    @PreAuthorize("@permissionService.hasPermission(authentication, 'palette.admin.view')")
    public Map<String, Object> adminPermission() {
        return Map.of("permission", "palette.admin.view", "granted", true);
    }
}
