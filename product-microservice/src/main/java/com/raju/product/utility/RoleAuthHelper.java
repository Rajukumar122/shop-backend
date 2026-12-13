package com.raju.product.utility;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

import com.raju.product.exception.ForbiddenException;

import jakarta.servlet.http.HttpServletRequest;

public final class RoleAuthHelper {

    private static final Set<String> ALLOWED_INVENTORY_ROLES = Set.of("ADMIN", "CASHIER");

    private RoleAuthHelper() {
    }

    public static void requireAdminOrCashier(HttpServletRequest request) {
        String rolesHeader = (String) request.getAttribute("roles");
        if (rolesHeader == null || rolesHeader.isBlank()) {
            throw new ForbiddenException("Access denied: missing staff role (ADMIN or CASHIER required).");
        }
        Set<String> normalized = Arrays.stream(rolesHeader.split("[~,\\s]+"))
            .map(String::trim)
            .filter(r -> !r.isEmpty())
            .map(String::toUpperCase)
            .map(r -> r.startsWith("ROLE_") ? r.substring(5) : r)
            .collect(Collectors.toSet());

        boolean authorized = normalized.stream().anyMatch(ALLOWED_INVENTORY_ROLES::contains);
        if (!authorized) {
            throw new ForbiddenException("Access denied: ADMIN or CASHIER role required for inventory operations.");
        }
    }

    public static String resolveActor(HttpServletRequest request) {
        String email = (String) request.getAttribute("userEmail");
        if (email != null && !email.isBlank()) {
            return email;
        }
        String userId = (String) request.getAttribute("userId");
        return (userId != null && !userId.isBlank()) ? userId : "SYSTEM";
    }
}
