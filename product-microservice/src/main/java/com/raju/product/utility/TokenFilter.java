package com.raju.product.utility;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class TokenFilter extends OncePerRequestFilter {

    @Value("${gateway.secret:}")
    private String gatewaySecret;

    @Value("${internal.service.secret:}")
    private String internalSecret;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        String path = request.getRequestURI();

        if (path != null && path.startsWith("/product/internal")) {
            String suppliedInternal = request.getHeader("X-Internal-Secret");
            String suppliedGateway = request.getHeader("X-Gateway-Secret");
            String expected = (internalSecret != null && !internalSecret.isBlank()) ? internalSecret : gatewaySecret;

            if (expected != null && !expected.isBlank()) {
                boolean validInternal = constantTimeEquals(expected, suppliedInternal)
                    || constantTimeEquals(expected, suppliedGateway);
                if (!validInternal) {
                    response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                    response.getWriter().write("Unauthorized internal service call");
                    return;
                }
            }
            String actor = request.getHeader("X-User-Email");
            if (actor != null && !actor.isBlank()) {
                request.setAttribute("userEmail", actor);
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

        request.setAttribute("userId", request.getHeader("X-User-Id"));
        request.setAttribute("userEmail", request.getHeader("X-User-Email"));
        request.setAttribute("roles", request.getHeader("X-Roles"));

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
