package org.institute.alumni.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpServletResponseWrapper;
import java.io.IOException;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Keeps the phone layout inside the phone. A page shown in the phone carries {@code embed=1}; when that page
 * posts a form or asks the visitor to sign in, the redirect that follows would drop it and the full desktop
 * site would appear inside the phone. This adds {@code embed=1} to redirects within this site, and only then.
 */
@Configuration
public class EmbedFilter {

    @Bean
    FilterRegistrationBean<OncePerRequestFilter> embedRedirects() {
        OncePerRequestFilter filter = new OncePerRequestFilter() {
            @Override
            protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
                    throws ServletException, IOException {
                if (request.getParameter("embed") == null) {
                    chain.doFilter(request, response);
                    return;
                }
                chain.doFilter(request, new HttpServletResponseWrapper(response) {
                    @Override
                    public void sendRedirect(String location) throws IOException {
                        super.sendRedirect(keep(location));
                    }
                });
            }
        };
        FilterRegistrationBean<OncePerRequestFilter> bean = new FilterRegistrationBean<>(filter);
        // Before the security filters, so the redirect to the sign-in page keeps the phone layout too.
        bean.setOrder(Ordered.HIGHEST_PRECEDENCE);
        return bean;
    }

    /** Adds embed=1 to a path on this site; leaves other sites, and links that already have it, alone. */
    public static String keep(String location) {
        if (location == null || !location.startsWith("/") || location.startsWith("//") || location.contains("embed=")) {
            return location;
        }
        int hash = location.indexOf('#');
        String path = hash < 0 ? location : location.substring(0, hash);
        String tail = hash < 0 ? "" : location.substring(hash);
        return path + (path.contains("?") ? "&" : "?") + "embed=1" + tail;
    }
}
