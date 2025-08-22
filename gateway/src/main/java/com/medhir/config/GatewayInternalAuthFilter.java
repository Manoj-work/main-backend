package com.medhir.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

@Component
public class GatewayInternalAuthFilter implements GlobalFilter {

    @Value("${internal.gateway-header}")
    private String headerName;

    @Value("${internal.gateway-secret}")
    private String headerValue;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        exchange.getRequest().mutate()
                .header(headerName, headerValue)
                .build();

        return chain.filter(exchange);
    }
}
