package org.institute.alumni.config;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.Serializable;
import java.util.Locale;
import java.util.Optional;
import org.institute.alumni.domain.Role;
import org.institute.alumni.domain.UserAccount;
import org.institute.alumni.repository.UserAccountRepository;
import org.springframework.security.config.oauth2.client.CommonOAuth2Provider;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

/**
 * "Continue with Google". Google only tells us who the visitor is; the site's own account decides what
 * they may do. A known, active email is signed in as that account. An unknown email is sent to the
 * registration form with the name and email filled in, and still waits for the office like anyone else.
 * The platform team's login is left out on purpose: it signs in with its password only.
 */
@Component
public class GoogleSignIn implements AuthenticationSuccessHandler {

    /** Session attribute: a visitor Google has confirmed who has not registered yet. */
    public static final String SIGNUP = "googleSignup";

    /** What Google confirmed about a visitor who is not registered yet. */
    public record Signup(String email, String name) implements Serializable {
    }

    private final AppProperties props;
    private final UserAccountRepository accounts;
    private final SiteSignIn site;

    public GoogleSignIn(AppProperties props, UserAccountRepository accounts, SiteSignIn site) {
        this.props = props;
        this.accounts = accounts;
        this.site = site;
    }

    /** Switched on only when a Google client id and secret have been given to the app. */
    public boolean isOn() {
        AppProperties.Google g = props.getGoogle();
        return g.getClientId() != null && !g.getClientId().isBlank()
                && g.getClientSecret() != null && !g.getClientSecret().isBlank();
    }

    public ClientRegistrationRepository registrations() {
        AppProperties.Google g = props.getGoogle();
        return new InMemoryClientRegistrationRepository(CommonOAuth2Provider.GOOGLE.getBuilder("google")
                .clientId(g.getClientId().trim())
                .clientSecret(g.getClientSecret().trim())
                .build());
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
            Authentication authentication) throws IOException, ServletException {
        String email = null;
        String name = null;
        boolean verified = false;
        if (authentication.getPrincipal() instanceof OAuth2User user) {
            email = user.getAttribute("email");
            name = user.getAttribute("name");
            Object flag = user.getAttribute("email_verified");
            verified = Boolean.TRUE.equals(flag) || "true".equals(flag);
        }
        // The Google token is never the site's sign-in: drop it, then decide from our own records.
        site.forget(request, response);

        if (email == null || email.isBlank() || !verified) {
            response.sendRedirect(request.getContextPath() + "/login?google=unverified");
            return;
        }
        String address = email.trim().toLowerCase(Locale.ENGLISH);
        Optional<UserAccount> found = accounts.findByEmailIgnoreCase(address);
        if (found.isEmpty()) {
            request.getSession().setAttribute(SIGNUP, new Signup(address, name == null ? "" : name.trim()));
            response.sendRedirect(request.getContextPath() + "/register");
            return;
        }
        UserAccount account = found.get();
        if (account.getRole() == Role.SUPER_ADMIN) {
            response.sendRedirect(request.getContextPath() + "/login?google=password");
            return;
        }
        if (!account.isEnabled()) {
            response.sendRedirect(request.getContextPath() + "/login?pending");
            return;
        }
        site.signIn(request, response, account);
    }
}
