package org.institute.alumni.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Each part of the admin desk needs one privilege. Spring Security already lets only admins into /admin;
 * this checks the privilege for the part asked for, fresh from the database, and answers 403 without it.
 */
@Configuration
public class PrivilegeGuard implements WebMvcConfigurer {

    /** Longest prefix first, so /admin/registrations is matched before /admin. */
    static final Map<String, String> NEEDS = new LinkedHashMap<>();
    static {
        NEEDS.put("/admin/registrations", "MEMBERS");
        NEEDS.put("/admin/logins", "MEMBERS");
        NEEDS.put("/admin/notes", "POSTS");
        NEEDS.put("/admin/tools", "POSTS");
        NEEDS.put("/admin/reunions", "EVENTS");
        NEEDS.put("/admin/chapters", "EVENTS");
        NEEDS.put("/admin/funds", "MONEY");
        NEEDS.put("/admin/issues", "CONTENT");
        NEEDS.put("/admin/people", "CONTENT");
        NEEDS.put("/admin/figures", "CONTENT");
        NEEDS.put("/admin/insights", "REPORTS");
        NEEDS.put("/admin/export", "REPORTS");
        NEEDS.put("/admin/log", "REPORTS");
        // /admin/settings is the read-only hub of records: any admin may open it; each link and section checks its own privilege.
    }

    private final Access access;
    private final Features features;

    public PrivilegeGuard(Access access, Features features) {
        this.access = access;
        this.features = features;
    }

    /** The privilege a path needs, or null when any admin may open it. */
    public static String needed(String path) {
        for (Map.Entry<String, String> e : NEEDS.entrySet()) {
            if (path.equals(e.getKey()) || path.startsWith(e.getKey() + "/") || path.startsWith(e.getKey() + ".")) {
                return e.getValue();
            }
        }
        return null;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new HandlerInterceptor() {
            @Override
            public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
                String path = request.getRequestURI().substring(request.getContextPath().length());
                if (!access.isAdmin()) {
                    response.sendError(HttpServletResponse.SC_FORBIDDEN);
                    return false;
                }
                String need = needed(path);
                if (need != null && !access.can(need)) {
                    response.sendError(HttpServletResponse.SC_FORBIDDEN);
                    return false;
                }
                return true;
            }
        }).addPathPatterns("/admin", "/admin/**");
        registry.addInterceptor(new HandlerInterceptor() {
            @Override
            public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
                if (!access.isSuper()) {
                    response.sendError(HttpServletResponse.SC_FORBIDDEN);
                    return false;
                }
                return true;
            }
        }).addPathPatterns("/super", "/super/**");
        // A section the platform team switched off for the visitor's institution answers with a plain page that says so.
        registry.addInterceptor(new HandlerInterceptor() {
            @Override
            public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
                String path = request.getRequestURI().substring(request.getContextPath().length());
                Features.Feature feature = features.at(path).orElse(null);
                if (feature == null || access.has(feature.key())) {
                    return true;
                }
                // The page is drawn here and now, with the status that says why.
                org.springframework.web.servlet.ModelAndView page = new org.springframework.web.servlet.ModelAndView("feature-off");
                page.setStatus(org.springframework.http.HttpStatus.FORBIDDEN);
                page.addObject("feature", feature.name());
                page.addObject("institution", access.mine().map(i -> i.getName()).orElse("your institution"));
                page.addObject("path", path);
                throw new org.springframework.web.servlet.ModelAndViewDefiningException(page);
            }
        }).addPathPatterns("/**").excludePathPatterns("/css/**", "/js/**", "/img/**", "/media/**", "/error", "/admin/**", "/super/**");
    }
}
