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

    @Bean
    UserDetailsService userDetailsService(UserAccountRepository accounts) {
        return email -> accounts.findByEmailIgnoreCase(email == null ? "" : email.trim())
                .map(AccountPrincipal::new)
                .orElseThrow(() -> new UsernameNotFoundException("No account for that email"));
    }

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/admin/**").hasRole("ADMIN")
                .requestMatchers("/account/**").authenticated()
                .requestMatchers(HttpMethod.POST, "/class-notes").authenticated()
                .requestMatchers(HttpMethod.POST, "/tools/**").authenticated()
                .requestMatchers("/tools/*/join").authenticated()
                .anyRequest().permitAll())
            .formLogin(form -> form
                .loginPage("/login")
                .usernameParameter("email")
                .defaultSuccessUrl("/account")
                // An account that is waiting for approval gets its own message.
                .failureHandler((request, response, ex) -> response.sendRedirect(
                        request.getContextPath() + (ex instanceof DisabledException ? "/login?pending" : "/login?error")))
                .permitAll())
            .logout(logout -> logout.logoutUrl("/logout").logoutSuccessUrl("/"))
            // The phone preview on the home page frames this same site.
            .headers(headers -> headers.frameOptions(frame -> frame.sameOrigin()));
        return http.build();
    }
}
