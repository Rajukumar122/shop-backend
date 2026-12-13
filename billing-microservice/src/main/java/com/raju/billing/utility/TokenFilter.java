package com.raju.billing.utility;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class TokenFilter extends OncePerRequestFilter {

    private static final Logger logger = LoggerFactory.getLogger(TokenFilter.class);

    @Value("${gateway.secret:}")
    private String gatewaySecret;

    @Value("${internal.service.secret:}")
    private String internalSecret;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        String path = request.getRequestURI();

        if (path != null && path.startsWith("/billing/internal")) {
            String suppliedInternal = request.getHeader("X-Internal-Secret");
            String suppliedGateway = request.getHeader("X-Gateway-Secret");
            String expected = (internalSecret != null && !internalSecret.isBlank()) ? internalSecret : gatewaySecret;

            if (expected != null && !expected.isBlank()) {
                boolean valid = constantTimeEquals(expected, suppliedInternal)
                    || constantTimeEquals(expected, suppliedGateway);
                if (!valid) {
                    response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                    response.getWriter().write("Unauthorized internal service call");
                    return;
                }
            }
            filterChain.doFilter(request, response);
            return;
        }

        String gatewayAuth = request.getHeader("X-Gateway-Auth");
        if (!"verified".equals(gatewayAuth)) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.getWriter().write("Request not verified by Gateway");
            return;
        }

        if (gatewaySecret != null && !gatewaySecret.isBlank()) {
            String suppliedGatewaySecret = request.getHeader("X-Gateway-Secret");
            if (!constantTimeEquals(gatewaySecret, suppliedGatewaySecret)) {
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                response.getWriter().write("Invalid gateway secret");
                return;
            }
        }

        String userId = request.getHeader("X-User-Id");
        String userEmail = request.getHeader("X-User-Email");
        String roles = request.getHeader("X-Roles");
        String name = request.getHeader("X-User-Full-Name");

        logger.debug("userId: {} userEmail: {} roles: {}", userId, userEmail, roles);
        request.setAttribute("userId", userId);
        request.setAttribute("userEmail", userEmail);
        request.setAttribute("name", name);
        request.setAttribute("roles", roles);

        filterChain.doFilter(request, response);
    }

    private static boolean constantTimeEquals(String expected, String supplied) {
        if (expected == null || supplied == null) {
            return false;
        }
        return MessageDigest.isEqual(
            expected.getBytes(StandardCharsets.UTF_8),
            supplied.getBytes(StandardCharsets.UTF_8)
        );
    }
}
