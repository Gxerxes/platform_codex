package com.palette.bff.downstream;

import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;
import java.util.Locale;
import java.util.Optional;

import org.springframework.stereotype.Component;

@Component
public class DownstreamRegistry {

    private final DownstreamProperties properties;

    public DownstreamRegistry(DownstreamProperties properties) {
        this.properties = properties;
        validateServices();
    }

    public Optional<DownstreamProperties.DownstreamService> find(String serviceName) {
        if (serviceName == null || !serviceName.matches("[A-Za-z0-9_-]{1,64}")) {
            return Optional.empty();
        }
        return Optional.ofNullable(properties.services().get(serviceName.toLowerCase(Locale.ROOT)));
    }

    private void validateServices() {
        properties.services().forEach((name, service) -> {
            if (name == null || !name.matches("[A-Za-z0-9_-]{1,64}")) {
                throw new IllegalArgumentException("Invalid downstream service name");
            }
            URI baseUrl = service.baseUrl();
            if (baseUrl == null || !(baseUrl.getScheme().equalsIgnoreCase("http")
                    || baseUrl.getScheme().equalsIgnoreCase("https"))
                    || baseUrl.getHost() == null || baseUrl.getUserInfo() != null) {
                throw new IllegalArgumentException("Invalid downstream base URL for " + name);
            }
            if (!service.allowPrivateAddress() && isPrivateAddress(baseUrl)) {
                throw new IllegalArgumentException("Private downstream address is not allowed for " + name);
            }
        });
    }

    private boolean isPrivateAddress(URI baseUrl) {
        try {
            InetAddress address = InetAddress.getByName(baseUrl.getHost());
            return address.isAnyLocalAddress()
                    || address.isLoopbackAddress()
                    || address.isLinkLocalAddress()
                    || address.isSiteLocalAddress();
        } catch (UnknownHostException ex) {
            return false;
        }
    }
}
