package org.institute.alumni.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.SavedRequestAwareAuthenticationSuccessHandler;

/** After a sign-in: back to the page that asked for it, otherwise to the right desk for the role. */
public class SignInTarget extends SavedRequestAwareAuthenticationSuccessHandler {

    @Override
    protected String determineTargetUrl(HttpServletRequest request, HttpServletResponse response,
            Authentication authentication) {
        if (authentication.getPrincipal() instanceof AccountPrincipal p) {
            if (p.isSuper()) {
                return "/super";
            }
            if (p.isAdmin()) {
                return "/admin";
            }
        }
        return "/account";
    }
}
