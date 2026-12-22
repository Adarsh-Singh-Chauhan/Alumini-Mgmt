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

    public PrivilegeGuard(Access access) {
        this.access = access;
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
    }
}
