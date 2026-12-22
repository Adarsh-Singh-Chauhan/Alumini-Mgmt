package org.institute.alumni.config;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.institute.alumni.domain.UserAccount;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Component;

/**
 * Signs a person in as their own account once something other than a password has proved who they are:
 * a Google sign-in, or a code sent to their mobile number. The rest of the site then sees the same
 * {@link AccountPrincipal} as after a password sign-in.
 */
@Component
public class SiteSignIn {

    private final SecurityContextRepository contexts = new HttpSessionSecurityContextRepository();
    private final SignInTarget target = new SignInTarget();

    /** Signs the account in and sends the browser to the page that asked for it, or to the right desk. */
    public void signIn(HttpServletRequest request, HttpServletResponse response, UserAccount account)
            throws IOException, ServletException {
        AccountPrincipal principal = new AccountPrincipal(account);
        Authentication signedIn = UsernamePasswordAuthenticationToken.authenticated(principal, null, principal.getAuthorities());
        // A new session id at the moment of signing in, so an id seen before the sign-in is of no use after it.
        if (request.getSession(false) != null) {
            request.changeSessionId();
        }
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(signedIn);
        SecurityContextHolder.setContext(context);
        contexts.saveContext(context, request, response);
        target.onAuthenticationSuccess(request, response, signedIn);
    }

    /** Makes sure nobody is signed in on this session. */
    public void forget(HttpServletRequest request, HttpServletResponse response) {
        SecurityContextHolder.clearContext();
        contexts.saveContext(SecurityContextHolder.createEmptyContext(), request, response);
    }
}
