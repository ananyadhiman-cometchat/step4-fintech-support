package com.fin.support.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

public class SecurityUtils {

    public static String currentUid() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) return null;
        return (String) auth.getPrincipal();
    }

    public static String currentRole() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) return null;
        return auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(a -> a.startsWith("ROLE_"))
                .map(a -> a.substring(5))
                .findFirst()
                .orElse(null);
    }

    public static boolean hasRole(String role) {
        return role.equals(currentRole());
    }

    public static boolean isAdmin() { return hasRole("admin"); }
    public static boolean isManager() { return hasRole("manager"); }
    public static boolean isAgent() { return hasRole("agent"); }
    public static boolean isCustomer() { return hasRole("customer"); }
    public static boolean isAdminOrManager() { return isAdmin() || isManager(); }
}
