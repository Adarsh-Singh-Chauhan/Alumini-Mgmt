package org.institute.alumni.service;

import java.security.SecureRandom;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;
import org.institute.alumni.domain.Institution;
import org.institute.alumni.domain.Privilege;
import org.institute.alumni.domain.Role;
import org.institute.alumni.domain.UserAccount;
import org.institute.alumni.repository.InstitutionRepository;
import org.institute.alumni.repository.UserAccountRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The super admin's work: institutions, their admin logins, and what each admin may do. */
@Service
public class PlatformService {

    private static final char[] SAFE = "abcdefghjkmnpqrstuvwxyz23456789".toCharArray();
    private static final SecureRandom RANDOM = new SecureRandom();

    private final InstitutionRepository institutions;
    private final UserAccountRepository accounts;
    private final PasswordEncoder encoder;
    private final OfficeLog log;

    public PlatformService(InstitutionRepository institutions, UserAccountRepository accounts, PasswordEncoder encoder, OfficeLog log) {
        this.institutions = institutions;
        this.accounts = accounts;
        this.encoder = encoder;
        this.log = log;
    }

    /** A password that is easy to read out on the phone: three groups of four, no look-alike letters. */
    public static String newPassword() {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < 12; i++) {
            if (i > 0 && i % 4 == 0) { b.append('-'); }
            b.append(SAFE[RANDOM.nextInt(SAFE.length)]);
        }
        return b.toString();
    }

    @Transactional
    public Institution createInstitution(String name, String shortName, Institution.Kind kind, String city, String state) {
        Institution i = new Institution();
        i.setName(name.trim());
        i.setShortName(shortName.trim().toUpperCase(Locale.ENGLISH));
        i.setKind(kind);
        i.setCity(city == null ? null : city.trim());
        i.setState(state == null ? null : state.trim());
        institutions.save(i);
        log.record("Added an institution", i.getName());
        return i;
    }

    /** Creates an admin login for an institution. Returns the password, which is shown once and not stored in plain text. */
    @Transactional
    public String createAdmin(Institution institution, String name, String email, String password, Set<Privilege> privileges) {
        String pass = password == null || password.isBlank() ? newPassword() : password;
        UserAccount a = new UserAccount();
        a.setEmail(email.trim().toLowerCase(Locale.ENGLISH));
        a.setPasswordHash(encoder.encode(pass));
        a.setRole(Role.ADMIN);
        a.setEnabled(true);
        a.setInstitution(institution);
        a.setDisplayName(name == null || name.isBlank() ? institution.getShortName() + " alumni office" : name.trim());
        a.setPrivileges(privileges.isEmpty() ? EnumSet.noneOf(Privilege.class) : EnumSet.copyOf(privileges));
        accounts.save(a);
        log.record("Created an admin login", a.getEmail() + " for " + institution.getShortName());
        return pass;
    }

    @Transactional
    public void setPrivileges(Long accountId, Set<Privilege> privileges) {
        UserAccount a = admin(accountId);
        a.setPrivileges(privileges.isEmpty() ? EnumSet.noneOf(Privilege.class) : EnumSet.copyOf(privileges));
        log.record("Changed an admin's privileges", a.getEmail() + ": " + (privileges.isEmpty() ? "none" : privileges.toString()));
    }

    @Transactional
    public boolean toggleAdmin(Long accountId) {
        UserAccount a = admin(accountId);
        a.setEnabled(!a.isEnabled());
        log.record(a.isEnabled() ? "Switched an admin login on" : "Suspended an admin login", a.getEmail());
        return a.isEnabled();
    }

    @Transactional
    public String resetPassword(Long accountId) {
        UserAccount a = admin(accountId);
        String pass = newPassword();
        a.setPasswordHash(encoder.encode(pass));
        log.record("Reset an admin's password", a.getEmail());
        return pass;
    }

    @Transactional
    public boolean toggleInstitution(Long id) {
        Institution i = institutions.findById(id).orElseThrow();
        i.setActive(!i.isActive());
        log.record(i.isActive() ? "Opened an institution" : "Closed an institution to new registrations", i.getName());
        return i.isActive();
    }

    /** Only institution admins are managed here; the super admin's own login is never changed from this page. */
    private UserAccount admin(Long id) {
        UserAccount a = accounts.findById(id).orElseThrow();
        if (a.getRole() != Role.ADMIN) {
            throw new IllegalArgumentException("Not an institution admin");
        }
        return a;
    }

    /** Changes an institution's own details. Its members, admins and records stay with it. */
    @Transactional
    public Institution updateInstitution(Long id, String name, String shortName, Institution.Kind kind, String city, String state, String welcome) {
        Institution i = institutions.findById(id).orElseThrow();
        i.setName(name.trim());
        i.setShortName(shortName.trim());
        i.setKind(kind);
        i.setCity(city == null || city.isBlank() ? null : city.trim());
        i.setState(state == null || state.isBlank() ? null : state.trim());
        i.setWelcome(welcome);
        log.record("Changed an institution's details", i.getName());
        return i;
    }

    /** Sets which sections are off for an institution's members and its admin. */
    @Transactional
    public Institution setFeaturesOff(Long id, java.util.Collection<String> off) {
        Institution i = institutions.findById(id).orElseThrow();
        i.setOff(off);
        log.record("Changed an institution's sections", i.getShortName() + ": "
                + (off.isEmpty() ? "everything on" : off.size() + " switched off (" + String.join(", ", i.getOff()) + ")"));
        return i;
    }

    // ---- Logins of every kind: the platform team's own, an institution's desks, and members

    /** Another login for the platform team. It can do everything, so it is logged by name. */
    @Transactional
    public String createSuper(String name, String email, String password) {
        String pass = password == null || password.isBlank() ? newPassword() : password;
        UserAccount a = new UserAccount();
        a.setEmail(email.trim().toLowerCase(Locale.ENGLISH));
        a.setPasswordHash(encoder.encode(pass));
        a.setRole(Role.SUPER_ADMIN);
        a.setEnabled(true);
        a.setDisplayName(name == null || name.isBlank() ? "Platform team" : name.trim());
        accounts.save(a);
        log.record("Created a platform team login", a.getEmail());
        return pass;
    }

    /** A new password for any login. Returned once; only its hash is stored. */
    @Transactional
    public String resetAnyPassword(Long accountId) {
        UserAccount a = accounts.findById(accountId).orElseThrow();
        String pass = newPassword();
        a.setPasswordHash(encoder.encode(pass));
        log.record("Reset a password", a.getEmail() + " (" + a.getRole().name().toLowerCase(Locale.ENGLISH).replace('_', ' ') + ")");
        return pass;
    }

    /**
     * Why this login cannot be suspended or switched on by the one acting, or null when it can: nobody
     * suspends the login they are signed in with, the last platform login stays on, and a member whose
     * registration is still waiting is approved at the admin desk, not switched on here.
     */
    public String whyNot(UserAccount target, Long actingId) {
        if (target.getId().equals(actingId)) {
            return "This is the login you are signed in with. Ask another member of the platform team to change it.";
        }
        if (target.getRole() == Role.SUPER_ADMIN && target.isEnabled() && accounts.countByRoleAndEnabledTrue(Role.SUPER_ADMIN) <= 1) {
            return "This is the only platform team login that is switched on. Make another one first.";
        }
        if (target.getRole() == Role.ALUMNUS && target.getAlumnus() != null && !target.getAlumnus().isApproved()) {
            return "This registration is still waiting. Approve it at the admin desk and the login switches on.";
        }
        return null;
    }

    /** Suspends a login or switches it on again. Returns true when it is on afterwards. */
    @Transactional
    public boolean toggleLogin(Long accountId, Long actingId) {
        UserAccount a = accounts.findById(accountId).orElseThrow();
        String why = whyNot(a, actingId);
        if (why != null) {
            throw new IllegalStateException(why);
        }
        a.setEnabled(!a.isEnabled());
        log.record(a.isEnabled() ? "Switched a login on" : "Suspended a login", a.getEmail());
        return a.isEnabled();
    }

    // ---- What an institution's own office may hand out. The rule in one place: never upwards, never sideways.

    /**
     * May this institution admin make a login of this kind? A member of its own institution: yes, with the
     * Members privilege. A desk: only with Settings, and only a desk that holds fewer privileges than the
     * admin's own, all of them among its own. So a head of office hands out desks, a desk hands out none,
     * and nobody below the platform team makes a head of office or a platform login.
     */
    public boolean mayMake(UserAccount actor, LoginKind kind) {
        if (!isOffice(actor)) {
            return false;
        }
        if (kind.isMember()) {
            return actor.has(Privilege.MEMBERS);
        }
        return kind.getRole() == Role.ADMIN && actor.has(Privilege.SETTINGS) && below(kind.getPrivileges(), actor.getPrivileges());
    }

    /**
     * May this institution admin replace the password of that login, or suspend it? Only inside its own
     * institution, never its own login, never the platform team's, and for a desk only one that holds fewer
     * privileges than its own.
     */
    public boolean mayManage(UserAccount actor, UserAccount target) {
        if (!isOffice(actor) || target == null || target.getId().equals(actor.getId()) || target.getRole() == Role.SUPER_ADMIN) {
            return false;
        }
        Institution theirs = target.getInstitution() != null ? target.getInstitution()
                : (target.getAlumnus() == null ? null : target.getAlumnus().getInstitution());
        if (theirs == null || !actor.getInstitution().getId().equals(theirs.getId())) {
            return false;
        }
        if (target.getRole() == Role.ALUMNUS) {
            return actor.has(Privilege.MEMBERS);
        }
        return actor.has(Privilege.SETTINGS) && below(target.getPrivileges(), actor.getPrivileges());
    }

    private static boolean isOffice(UserAccount a) {
        return a != null && a.isEnabled() && a.getRole() == Role.ADMIN && a.getInstitution() != null;
    }

    /** Every one of theirs is among mine, and I hold at least one more. */
    private static boolean below(Set<Privilege> theirs, Set<Privilege> mine) {
        return mine.containsAll(theirs) && mine.size() > theirs.size();
    }
}
