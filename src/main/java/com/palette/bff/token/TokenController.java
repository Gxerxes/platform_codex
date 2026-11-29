package com.palette.bff.token;

import java.util.Optional;

import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth/tokens")
public class TokenController {

    private final PaletteTokenService tokenService;

    public TokenController(PaletteTokenService tokenService) {
        this.tokenService = tokenService;
    }

    @GetMapping("/status")
    public TokenStatus status(Authentication authentication,
                             @RequestParam(defaultValue = "keycloak") String registrationId) {
        Optional<OAuth2AuthorizedClient> client = tokenService.findClient(authentication, registrationId);
        return tokenService.status(client.orElse(null), registrationId);
    }
}
