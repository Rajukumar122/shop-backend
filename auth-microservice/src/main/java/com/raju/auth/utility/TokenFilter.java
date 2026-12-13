package com.raju.auth.utility;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;


import org.slf4j.Logger;
import org.slf4j.LoggerFactory;



@Component
public class TokenFilter extends OncePerRequestFilter {

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) throws ServletException {
        String path = request.getRequestURI();
        // Public endpoints skip
        return path.equals("/auth/login") 
            || path.equals("/auth/register") 
            || path.startsWith("/auth/internal");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        // ✅ Gateway injected header check
        String gatewayAuth = request.getHeader("X-Gateway-Auth");

        if (gatewayAuth == null || !gatewayAuth.equals("verified")) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.getWriter().write("Request not verified by Gateway");
            return;
        }

        // ✅ Gateway already injected user identity
        String userId = request.getHeader("X-User-Id");
        String userEmail = request.getHeader("X-User-Email");
        String roles = request.getHeader("X-Roles");

        // तुम चाहो तो इन headers को request attribute में set कर सकते हो
        request.setAttribute("userId", userId);
        request.setAttribute("userEmail", userEmail);
        request.setAttribute("roles", roles);

        // आगे controller तक जाने दो
        filterChain.doFilter(request, response);
    }
}
