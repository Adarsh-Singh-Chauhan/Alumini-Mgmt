package org.institute.alumni.config;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Optional;
import org.institute.alumni.domain.Alumnus;
import org.institute.alumni.domain.Institution;
import org.institute.alumni.domain.Privilege;
import org.institute.alumni.domain.Role;
import org.institute.alumni.domain.UserAccount;
import org.institute.alumni.repository.UserAccountRepository;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * Who may do what, read fresh from the database on every request, so a privilege the super admin grants or
 * takes away applies at once, without the admin signing in again. Templates use it as {@code @access}.
 */
@Component("access")
public class Access {

    private static final String KEY = Access.class.getName();

    private final Site site;
    private final UserAccountRepository accounts;

    private final ToolShelf shelf;
    private final Features features;

    public Access(Site site, UserAccountRepository accounts, ToolShelf shelf, Features features) {
        this.site = site;
        this.accounts = accounts;
        this.shelf = shelf;
        this.features = features;
    }

    /** The institution of whoever is signed in: an admin's, or a member's own. Empty for visitors and the super admin. */
    public Optional<Institution> mine() {
        if (isSuper()) {
            return Optional.empty();
        }
        return account().map(a -> a.getInstitution() != null ? a.getInstitution()
                : (a.getAlumnus() == null ? null : a.getAlumnus().getInstitution()));
    }

    /**
     * Is this section on for whoever is looking? The platform team switches sections off for one institution;
     * its members and its admin then do not get them. A tool made for one institution is only for its people.
     */
    public boolean has(String key) {
        if (isSuper()) {
            return true;
        }
        Institution mine = mine().orElse(null);
        Long only = shelf.find(key).map(tool -> tool.onlyFor).orElse(null);
        if (only != null && (mine == null || !only.equals(mine.getId()))) {
            return false;
        }
        return mine == null || !mine.isOff(key);
    }

    /** True when a group on the tool shelf has at least one tool to show. */
    public boolean any(ToolShelf.Group group) {
        return group.tools.stream().anyMatch(tool -> has(tool.key));
    }

    /** The same question for a link: true unless the link leads to a section that is off. */
    public boolean opens(String path) {
        return features.at(path).map(feature -> has(feature.key())).orElse(true);
    }

    /** The signed-in account, loaded once per request. */
    public Optional<UserAccount> account() {
        AccountPrincipal me = site.getMe();
        if (me == null) {
            return Optional.empty();
        }
        RequestAttributes attrs = RequestContextHolder.getRequestAttributes();
        HttpServletRequest request = attrs instanceof ServletRequestAttributes s ? s.getRequest() : null;
        if (request != null && request.getAttribute(KEY) instanceof UserAccount cached) {
            return Optional.of(cached);
        }
        Optional<UserAccount> found = accounts.findById(me.getAccountId());
        found.ifPresent(a -> { if (request != null) { request.setAttribute(KEY, a); } });
        return found;
    }

    public boolean isSuper() {
        return account().map(a -> a.getRole() == Role.SUPER_ADMIN && a.isEnabled()).orElse(false);
    }

    public boolean isAdmin() {
        return account().map(a -> a.isEnabled() && (a.getRole() == Role.ADMIN || a.getRole() == Role.SUPER_ADMIN)).orElse(false);
    }

    /** True if the signed-in admin holds this privilege. The super admin holds them all. */
    public boolean can(String privilege) {
        Privilege p = Privilege.valueOf(privilege);
        return account().map(a -> a.isEnabled() && a.has(p)).orElse(false);
    }

    /** The institution an admin looks after; empty for the super admin, who sees every institution. */
    public Optional<Institution> scope() {
        if (isSuper()) {
            return Optional.empty();
        }
        return account().map(a -> a.getInstitution());
    }

    /** Whether the signed-in admin may act on this member's record. */
    public boolean covers(Alumnus alumnus) {
        if (isSuper()) {
            return true;
        }
        Institution mine = account().map(a -> a.getInstitution()).orElse(null);
        return mine != null && alumnus.getInstitution() != null && mine.getId().equals(alumnus.getInstitution().getId());
    }

    public String institutionName() {
        return isSuper() ? "All institutions"
                : account().map(a -> a.getInstitution()).map(i -> i.getName()).orElse("");
    }

    /** May the signed-in admin open this admin page? Used to hide links that would only answer "not allowed". */
    public boolean canOpen(String path) {
        if (!isAdmin()) {
            return false;
        }
        if (path.startsWith("/super")) {
            return isSuper();
        }
        String need = PrivilegeGuard.needed(path);
        return need == null || can(need);
    }

    /** Every privilege, in order, for pages that list them. */
    public org.institute.alumni.domain.Privilege[] getAll() {
        return org.institute.alumni.domain.Privilege.values();
    }
}
