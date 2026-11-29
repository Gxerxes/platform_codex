package com.palette.bff.downstream;

import com.palette.bff.observability.CorrelationIdFilter;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/downstream")
public class DownstreamController {

    private final DownstreamGateway gateway;

    public DownstreamController(DownstreamGateway gateway) {
        this.gateway = gateway;
    }

    @GetMapping("/{serviceName}/**")
    public ResponseEntity<byte[]> get(@PathVariable String serviceName,
                                      HttpServletRequest request,
                                      org.springframework.http.HttpEntity<byte[]> entity) {
        String correlationId = (String) request.getAttribute(CorrelationIdFilter.CORRELATION_ID_ATTRIBUTE);
        if (correlationId == null) {
            correlationId = "unavailable";
        }

        String path = request.getRequestURI()
                .substring(request.getRequestURI().indexOf("/api/downstream/") + "/api/downstream/".length());
        int slash = path.indexOf('/');
        if (slash >= 0) {
            path = path.substring(slash + 1);
        } else {
            path = "";
        }

        return gateway.get(serviceName, path, entity.getHeaders(), correlationId);
    }
}
