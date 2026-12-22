package org.institute.alumni.web;

import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.institute.alumni.config.Access;
import org.institute.alumni.domain.Alumnus;
import org.institute.alumni.domain.Institution;
import org.institute.alumni.domain.Role;
import org.institute.alumni.domain.UserAccount;
import org.institute.alumni.repository.InstitutionRepository;
import org.institute.alumni.repository.ProgrammeRepository;
import org.institute.alumni.repository.UserAccountRepository;
import org.institute.alumni.service.LoginKind;
import org.institute.alumni.service.OfficeLog;
import org.institute.alumni.service.PlatformService;
import org.institute.alumni.service.RegistrationForm;
import org.institute.alumni.service.RegistrationService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * Every login on the platform, in the super admin's hands: the platform team's own, each institution's desks,
 * and members. From here a login is made and its email and password handed over, a password is replaced, and
 * a login is suspended or switched on again. Only the super admin gets here (Spring Security and
 * PrivilegeGuard both check /super).
 */
@Controller
@RequestMapping("/super/logins")
public class LoginsController {

    /** The list shows this many; the search narrows it down. */
    static final int MOST = 60;

    private final UserAccountRepository accounts;
    private final InstitutionRepository institutions;
    private final ProgrammeRepository programmes;
    private final PlatformService platform;
    private final RegistrationService registration;
    private final Access access;
    private final OfficeLog log;

    public LoginsController(UserAccountRepository accounts, InstitutionRepository institutions, ProgrammeRepository programmes,
            PlatformService platform, RegistrationService registration, Access access, OfficeLog log) {
        this.accounts = accounts;
        this.institutions = institutions;
        this.programmes = programmes;
        this.platform = platform;
        this.registration = registration;
        this.access = access;
        this.log = log;
    }

    private Long me() {
        return access.account().map(UserAccount::getId).orElse(null);
    }

    private static Specification<UserAccount> matching(String show, Long institution, String q) {
        return (root, query, cb) -> {
            List<Predicate> all = new ArrayList<>();
            switch (show) {
                case "team" -> all.add(cb.equal(root.get("role"), Role.SUPER_ADMIN));
                case "admins" -> all.add(cb.equal(root.get("role"), Role.ADMIN));
                case "alumni" -> all.add(cb.equal(root.get("role"), Role.ALUMNUS));
                case "all" -> { }
                default -> all.add(root.get("role").in(Role.SUPER_ADMIN, Role.ADMIN));
            }
            if (institution != null) {
                all.add(cb.equal(root.get("institution").get("id"), institution));
            }
            if (q != null && !q.isBlank()) {
                String like = "%" + q.trim().toLowerCase(Locale.ENGLISH).replace("%", "").replace("_", "") + "%";
                Join<UserAccount, Alumnus> member = root.join("alumnus", JoinType.LEFT);
                all.add(cb.or(cb.like(cb.lower(root.get("email")), like),
                        cb.like(cb.lower(cb.coalesce(root.<String>get("displayName"), "")), like),
                        cb.like(cb.lower(cb.coalesce(member.<String>get("fullName"), "")), like)));
            }
            // The platform team first, then the offices, then members; by email inside each. (Not for the count.)
            if (query != null && query.getResultType() != Long.class && query.getResultType() != long.class) {
                query.orderBy(cb.asc(cb.selectCase()
                        .when(cb.equal(root.get("role"), Role.SUPER_ADMIN), 0)
                        .when(cb.equal(root.get("role"), Role.ADMIN), 1).otherwise(2)), cb.asc(root.get("email")));
            }
            return cb.and(all.toArray(Predicate[]::new));
        };
    }

    @GetMapping
    public String list(@RequestParam(name = "show", defaultValue = "staff") String show,
            @RequestParam(name = "institution", required = false) Long institution,
            @RequestParam(name = "q", required = false) String q, Model model) {
        String which = List.of("staff", "team", "admins", "alumni", "all").contains(show) ? show : "staff";
        String words = q == null ? "" : q.trim();
        if (words.length() > 80) {
            words = words.substring(0, 80);
        }
        Page<UserAccount> page = accounts.findAll(matching(which, institution, words), PageRequest.of(0, MOST));
        Long me = me();
        Map<Long, String> locked = new LinkedHashMap<>();
        for (UserAccount u : page.getContent()) {
            String why = platform.whyNot(u, me);
            if (why != null) {
                locked.put(u.getId(), why);
            }
        }
        UriComponentsBuilder back = UriComponentsBuilder.fromPath("/super/logins").queryParam("show", which);
        if (institution != null) {
            back.queryParam("institution", institution);
        }
        if (!words.isEmpty()) {
            back.queryParam("q", words);
        }
        model.addAttribute("logins", page.getContent());
        model.addAttribute("total", page.getTotalElements());
        model.addAttribute("locked", locked);
        model.addAttribute("me", me);
        model.addAttribute("show", which);
        model.addAttribute("q", words);
        model.addAttribute("chosen", institution);
        model.addAttribute("back", back.build().encode().toUriString());
        model.addAttribute("institutions", institutions.findAllByOrderByNameAsc());
        model.addAttribute("programmes", programmes.findAllByOrderByCodeAsc());
        model.addAttribute("kinds", LoginKind.values());
        if (!model.containsAttribute("draft")) {
            model.addAttribute("draft", Map.of());
        }
        return "super/logins";
    }

    private static String trimmed(String text) {
        return text == null ? "" : text.trim();
    }

    @PostMapping
    public String create(@RequestParam("kind") LoginKind kind, @RequestParam(name = "name", required = false) String name,
            @RequestParam("email") String email, @RequestParam(name = "password", required = false) String password,
            @RequestParam(name = "institution", required = false) Long institutionId,
            @RequestParam(name = "programme", required = false) Long programmeId,
            @RequestParam(name = "batchYear", required = false) Integer batchYear,
            @RequestParam(name = "rollNumber", required = false) String rollNumber,
            @RequestParam(name = "city", required = false) String city,
            @RequestParam(name = "country", required = false) String country, RedirectAttributes redirect) {
        String who = trimmed(name);
        String mail = trimmed(email).toLowerCase(Locale.ENGLISH);
        String pass = password == null ? "" : password;
        Institution institution = institutionId == null ? null : institutions.findById(institutionId).orElse(null);

        String problem = null;
        if (!mail.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+") || mail.length() > 160) {
            problem = "That email does not look right.";
        } else if (accounts.existsByEmailIgnoreCase(mail) || registration.emailTaken(mail)) {
            problem = "There is already a login or a registration with this email.";
        } else if (!pass.isEmpty() && (pass.length() < 10 || pass.length() > 72)) {
            problem = "Use at least 10 characters for the password, or leave it empty and one is made.";
        } else if (who.length() > 120) {
            problem = "Keep the name under 120 characters.";
        } else if (kind.isOfOneInstitution() && institution == null) {
            problem = "Choose the institution this login belongs to.";
        } else if (kind.isMember()) {
            if (who.isEmpty()) {
                problem = "Give the member's full name.";
            } else if (!institution.isActive()) {
                problem = "That institution is closed to new members. Open it first.";
            } else if (programmeId == null || programmes.findById(programmeId).isEmpty()) {
                problem = "Choose the member's programme.";
            } else if (!registration.yearAllowed(batchYear)) {
                problem = "Give the batch year: a year of graduation that has passed.";
            } else if (trimmed(city).isEmpty() || trimmed(city).length() > 80 || trimmed(country).length() > 80 || trimmed(rollNumber).length() > 40) {
                problem = "Give the member's city, and keep the city, country and roll number short.";
            }
        }
        if (problem != null) {
            // What was typed comes back into the form, all but the password.
            Map<String, Object> draft = new LinkedHashMap<>();
            draft.put("kind", kind.name());
            draft.put("name", who);
            draft.put("email", trimmed(email));
            draft.put("institution", institutionId);
            draft.put("programme", programmeId);
            draft.put("batchYear", batchYear);
            draft.put("rollNumber", trimmed(rollNumber));
            draft.put("city", trimmed(city));
            draft.put("country", trimmed(country));
            redirect.addFlashAttribute("draft", draft);
            redirect.addFlashAttribute("notice", problem + " Nothing was made.");
            return "redirect:/super/logins#new";
        }

        String made;
        String owner;
        if (kind.isMember()) {
            made = pass.isEmpty() ? PlatformService.newPassword() : pass;
            RegistrationForm form = new RegistrationForm();
            form.setFullName(who);
            form.setInstitutionId(institution.getId());
            form.setProgrammeId(programmeId);
            form.setBatchYear(batchYear);
            form.setRollNumber(trimmed(rollNumber).isEmpty() ? "Not on record" : trimmed(rollNumber));
            form.setEmail(mail);
            form.setCity(trimmed(city));
            form.setCountry(trimmed(country).isEmpty() ? "India" : trimmed(country));
            form.setPassword(made);
            registration.addApproved(form);
            log.record("Created a member login", mail + " for " + institution.getShortName());
            owner = who + ", alumnus of " + institution.getName();
        } else if (kind == LoginKind.SUPER) {
            made = platform.createSuper(who, mail, pass);
            owner = (who.isEmpty() ? "a member" : who) + " of the platform team";
        } else {
            made = platform.createAdmin(institution, who, mail, pass, kind.getPrivileges());
            owner = institution.getName() + ": " + kind.getLabel();
        }
        redirect.addFlashAttribute("credentials", Map.of("email", mail, "password", made, "for", owner));
        return "redirect:/super/logins?show=" + (kind.isMember() ? "alumni" : (kind == LoginKind.SUPER ? "team" : "admins"))
                + "&q=" + java.net.URLEncoder.encode(mail, java.nio.charset.StandardCharsets.UTF_8);
    }

    @PostMapping("/{id}/reset")
    public String reset(@PathVariable("id") Long id, @RequestParam(name = "back", required = false) String back, RedirectAttributes redirect) {
        UserAccount a = accounts.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        String pass = platform.resetAnyPassword(id);
        redirect.addFlashAttribute("credentials", Map.of("email", a.getEmail(), "password", pass, "for", describe(a)));
        return "redirect:" + safeBack(back);
    }

    @PostMapping("/{id}/toggle")
    public String toggle(@PathVariable("id") Long id, @RequestParam(name = "back", required = false) String back, RedirectAttributes redirect) {
        UserAccount a = accounts.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        try {
            boolean on = platform.toggleLogin(id, me());
            redirect.addFlashAttribute("notice", on ? a.getEmail() + " is switched on and can sign in again."
                    : a.getEmail() + " is suspended. It cannot sign in, on the website or in the app.");
        } catch (IllegalStateException e) {
            redirect.addFlashAttribute("notice", e.getMessage() + " Nothing was changed.");
        }
        return "redirect:" + safeBack(back);
    }

    private static String describe(UserAccount a) {
        if (a.getRole() == Role.SUPER_ADMIN) {
            return "the platform team";
        }
        String where = a.getInstitution() == null ? "" : a.getInstitution().getName();
        if (a.getRole() == Role.ADMIN) {
            return where + ": admin desk";
        }
        return (a.getAlumnus() == null ? "a member" : a.getAlumnus().getFullName()) + (where.isEmpty() ? "" : ", alumnus of " + where);
    }

    /** Only the list itself, with its own filters, is followed back to. */
    private static String safeBack(String back) {
        return back != null && back.matches("/super/logins(\\?[A-Za-z0-9=&%+._@-]*)?") ? back : "/super/logins";
    }
}
