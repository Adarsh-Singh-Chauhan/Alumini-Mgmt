package org.institute.alumni.config;

import org.institute.alumni.repository.UserAccountRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /** The password sign-in goes by email. A mobile number signs in with a code instead (see OtpService). */
    @Bean
    UserDetailsService userDetailsService(UserAccountRepository accounts) {
        return typed -> accounts.findByEmailIgnoreCase(typed == null ? "" : typed.trim())
                .map(account -> new AccountPrincipal(account))
                .orElseThrow(() -> new UsernameNotFoundException("No account for that email"));
    }

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http, GoogleSignIn google) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/super", "/super/**").hasRole("SUPER_ADMIN")
                .requestMatchers("/admin", "/admin/**").hasAnyRole("ADMIN", "SUPER_ADMIN")
                .requestMatchers("/account/**").authenticated()
                .requestMatchers(HttpMethod.POST, "/class-notes").authenticated()
                .requestMatchers(HttpMethod.POST, "/tools/**").authenticated()
                .requestMatchers("/tools/*/join").authenticated()
                .anyRequest().permitAll())
            .formLogin(form -> form
                .loginPage("/login")
                .usernameParameter("email")
                .successHandler(new SignInTarget())
                // An account that is waiting for approval gets its own message.
                .failureHandler((request, response, ex) -> response.sendRedirect(
                        request.getContextPath() + (ex instanceof DisabledException ? "/login?pending" : "/login?error")))
                .permitAll())
            .logout(logout -> logout.logoutUrl("/logout").logoutSuccessUrl("/"))
            // The phone preview on the home page frames this same site.
            .headers(headers -> headers.frameOptions(frame -> frame.sameOrigin()));

        // "Continue with Google". The client is looked up when someone presses the button, so the platform team
        // can set it from the console. Until there is one, the button's address says so on the sign-in page.
        http.oauth2Login(oauth -> oauth
            .loginPage("/login")
            .clientRegistrationRepository(google.registrations())
            .successHandler(google)
            .failureHandler((request, response, ex) -> response.sendRedirect(
                    request.getContextPath() + "/login?google=failed")));
        http.addFilterBefore(new org.springframework.web.filter.OncePerRequestFilter() {
            @Override
            protected void doFilterInternal(jakarta.servlet.http.HttpServletRequest request,
                    jakarta.servlet.http.HttpServletResponse response, jakarta.servlet.FilterChain chain)
                    throws jakarta.servlet.ServletException, java.io.IOException {
                String path = request.getRequestURI().substring(request.getContextPath().length());
                if (path.startsWith("/oauth2/authorization/") && !google.isOn()) {
                    response.sendRedirect(request.getContextPath() + "/login?google=off");
                    return;
                }
                chain.doFilter(request, response);
            }
        }, org.springframework.security.oauth2.client.web.OAuth2AuthorizationRequestRedirectFilter.class);
        return http.build();
    }
}
