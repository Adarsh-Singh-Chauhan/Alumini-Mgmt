package org.institute.alumni.config;

import java.util.Collection;
import java.util.List;
import org.institute.alumni.domain.Role;
import org.institute.alumni.domain.UserAccount;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

/** The signed-in person, as Spring Security sees them. */
public class AccountPrincipal implements UserDetails {

    private static final long serialVersionUID = 1L;

    private final Long accountId;
    private final Long alumnusId;
    private final String email;
    private final String passwordHash;
    private final String displayName;
    private final Role role;
    private final boolean enabled;

    public AccountPrincipal(UserAccount account) {
        this.accountId = account.getId();
        this.alumnusId = account.getAlumnus() == null ? null : account.getAlumnus().getId();
        this.email = account.getEmail();
        this.passwordHash = account.getPasswordHash();
        this.displayName = account.getAlumnus() != null ? account.getAlumnus().getFullName()
                : account.getDisplayName() != null ? account.getDisplayName()
                : account.getRole() == Role.SUPER_ADMIN ? "Platform team" : "Alumni office";
        this.role = account.getRole();
        this.enabled = account.isEnabled();
    }

    public Long getAccountId() { return accountId; }
    public Long getAlumnusId() { return alumnusId; }
    public String getDisplayName() { return displayName; }
    /** An institution admin or the platform team: both use the admin desk. */
    public boolean isAdmin() { return role == Role.ADMIN || role == Role.SUPER_ADMIN; }
    public boolean isSuper() { return role == Role.SUPER_ADMIN; }
    public Role getRole() { return role; }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    @Override public String getPassword() { return passwordHash; }
    @Override public String getUsername() { return email; }
    @Override public boolean isEnabled() { return enabled; }
    @Override public boolean isAccountNonExpired() { return true; }
    @Override public boolean isAccountNonLocked() { return true; }
    @Override public boolean isCredentialsNonExpired() { return true; }
}
