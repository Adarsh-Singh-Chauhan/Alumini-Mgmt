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

        // "Continue with Google" exists only when the app has been given a Google client id and secret.
        if (google.isOn()) {
            http.oauth2Login(oauth -> oauth
                .loginPage("/login")
                .clientRegistrationRepository(google.registrations())
                .successHandler(google)
                .failureHandler((request, response, ex) -> response.sendRedirect(
                        request.getContextPath() + "/login?google=failed")));
        }
        return http.build();
    }
}
