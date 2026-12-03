package com.zambacare.security;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

@Component
public class RoleBasedAuthenticationSuccessHandler implements AuthenticationSuccessHandler {
    private static final String STAFF_ROLE = "ROLE_ESPECIALISTA";

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request,
                                        HttpServletResponse response,
                                        Authentication authentication) throws IOException, ServletException {
        boolean staff = authentication.getAuthorities().stream()
            .anyMatch(authority -> STAFF_ROLE.equals(authority.getAuthority()));
        response.sendRedirect(request.getContextPath() + (staff ? "/dashboard" : "/portal/cliente"));
    }
}
