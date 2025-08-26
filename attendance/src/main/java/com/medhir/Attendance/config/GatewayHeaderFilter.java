package com.medhir.Attendance.config;

import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class GatewayHeaderFilter implements Filter {

    @Value("${internal.gateway-header}")
    private String headerName;

    @Value("${internal.gateway-secret}")
    private String expectedSecret;

    @Override
    public void doFilter(ServletRequest servletRequest, ServletResponse servletResponse, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest request = (HttpServletRequest) servletRequest;

        // Skip filter for actuator endpoints
        String path = request.getRequestURI();
        if (path.startsWith("/actuator")) {
            chain.doFilter(servletRequest, servletResponse);
            return;
        }

        String receivedSecret = request.getHeader(headerName);

        if (!expectedSecret.equals(receivedSecret)) {
            ((HttpServletResponse) servletResponse).sendError(HttpServletResponse.SC_FORBIDDEN,
                    "Access denied: Invalid gateway token");
            return;
        }

        chain.doFilter(servletRequest, servletResponse);
    }
}
