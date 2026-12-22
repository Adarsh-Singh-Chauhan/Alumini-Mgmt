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
}
