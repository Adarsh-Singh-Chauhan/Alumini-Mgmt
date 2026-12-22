package org.institute.alumni.web;

import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.institute.alumni.config.Access;
import org.institute.alumni.domain.Alumnus;
import org.institute.alumni.domain.Institution;
import org.institute.alumni.domain.Privilege;
import org.institute.alumni.domain.Role;
import org.institute.alumni.domain.UserAccount;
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
 * An institution's own Logins page. The college or school the platform team gave an admin login to can hand out
 * logins itself: to its members, and (the head of office) to the desks under it. Everything here stays inside
 * that one institution. The rule for who may make or change what is {@link PlatformService#mayMake} and
 * {@link PlatformService#mayManage}; it is asked again on every request, from the database, never from the form.
 */
@Controller
@RequestMapping("/admin/logins")
public class OfficeLoginsController {

    /** The list shows this many; the search narrows it down. */
    static final int MOST = 60;

    private final UserAccountRepository accounts;
    private final ProgrammeRepository programmes;
    private final PlatformService platform;
    private final RegistrationService registration;
    private final Access access;
    private final OfficeLog log;

    public OfficeLoginsController(UserAccountRepository accounts, ProgrammeRepository programmes, PlatformService platform,
            RegistrationService registration, Access access, OfficeLog log) {
        this.accounts = accounts;
        this.programmes = programmes;
        this.platform = platform;
        this.registration = registration;
        this.access = access;
        this.log = log;
    }

    /** The institution admin who is asking, read fresh. Anyone else is refused. */
    private UserAccount office() {
        UserAccount a = access.account().orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN));
        if (!a.isEnabled() || a.getRole() != Role.ADMIN || a.getInstitution() == null) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        return a;
    }

    /** The kinds this admin may hand out, members first. */
    private List<LoginKind> kindsFor(UserAccount me) {
        List<LoginKind> out = new ArrayList<>();
        if (platform.mayMake(me, LoginKind.ALUMNUS)) {
            out.add(LoginKind.ALUMNUS);
        }
        for (LoginKind k : LoginKind.values()) {
            if (k.isOffice() && platform.mayMake(me, k)) {
                out.add(k);
            }
        }
        return out;
    }

    private static Specification<UserAccount> matching(Long institution, boolean desks, boolean members, String q) {
        return (root, query, cb) -> {
            List<Predicate> all = new ArrayList<>();
            all.add(cb.equal(root.get("institution").get("id"), institution));
            List<Role> roles = new ArrayList<>();
            if (desks) {
                roles.add(Role.ADMIN);
            }
            if (members) {
                roles.add(Role.ALUMNUS);
            }
            all.add(roles.isEmpty() ? cb.disjunction() : root.get("role").in(roles));
            if (q != null && !q.isBlank()) {
                String like = "%" + q.trim().toLowerCase(Locale.ENGLISH).replace("%", "").replace("_", "") + "%";
                Join<UserAccount, Alumnus> member = root.join("alumnus", JoinType.LEFT);
                all.add(cb.or(cb.like(cb.lower(root.get("email")), like),
                        cb.like(cb.lower(cb.coalesce(root.<String>get("displayName"), "")), like),
                        cb.like(cb.lower(cb.coalesce(member.<String>get("fullName"), "")), like)));
            }
            if (query != null && query.getResultType() != Long.class && query.getResultType() != long.class) {
                query.orderBy(cb.asc(cb.selectCase().when(cb.equal(root.get("role"), Role.ADMIN), 0).otherwise(1)), cb.asc(root.get("email")));
            }
            return cb.and(all.toArray(Predicate[]::new));
        };
    }

    @GetMapping
    public String list(@RequestParam(name = "show", defaultValue = "all") String show,
            @RequestParam(name = "q", required = false) String q, Model model) {
        if (access.isSuper()) {
            return "redirect:/super/logins";     // the platform team has the page for every institution
        }
        UserAccount me = office();
        Institution mine = me.getInstitution();
        boolean seesDesks = me.has(Privilege.SETTINGS);
        String which = List.of("all", "desks", "members").contains(show) ? show : "all";
        if (!seesDesks) {
            which = "members";
        }
        String words = q == null ? "" : q.trim();
        if (words.length() > 80) {
            words = words.substring(0, 80);
        }
        Page<UserAccount> page = accounts.findAll(
                matching(mine.getId(), seesDesks && !which.equals("members"), !which.equals("desks"), words), PageRequest.of(0, MOST));
        Set<Long> open = new HashSet<>();
        Map<Long, String> waiting = new LinkedHashMap<>();
        for (UserAccount u : page.getContent()) {
            if (platform.mayManage(me, u)) {
                open.add(u.getId());
                String why = platform.whyNot(u, me.getId());
                if (why != null) {
                    waiting.put(u.getId(), why);
                }
            }
        }
        UriComponentsBuilder back = UriComponentsBuilder.fromPath("/admin/logins").queryParam("show", which);
        if (!words.isEmpty()) {
            back.queryParam("q", words);
        }
        model.addAttribute("logins", page.getContent());
        model.addAttribute("total", page.getTotalElements());
        model.addAttribute("open", open);
        model.addAttribute("waiting", waiting);
        model.addAttribute("me", me.getId());
        model.addAttribute("show", which);
        model.addAttribute("q", words);
        model.addAttribute("seesDesks", seesDesks);
        model.addAttribute("institution", mine);
        model.addAttribute("back", back.build().encode().toUriString());
        model.addAttribute("programmes", programmes.findAllByOrderByCodeAsc());
        model.addAttribute("kinds", kindsFor(me));
        if (!model.containsAttribute("draft")) {
            model.addAttribute("draft", Map.of());
        }
        return "admin/logins";
    }

    private static String trimmed(String text) {
        return text == null ? "" : text.trim();
    }

    @PostMapping
    public String create(@RequestParam("kind") LoginKind kind, @RequestParam(name = "name", required = false) String name,
            @RequestParam("email") String email, @RequestParam(name = "password", required = false) String password,
            @RequestParam(name = "programme", required = false) Long programmeId,
            @RequestParam(name = "batchYear", required = false) Integer batchYear,
            @RequestParam(name = "rollNumber", required = false) String rollNumber,
            @RequestParam(name = "city", required = false) String city,
            @RequestParam(name = "country", required = false) String country, RedirectAttributes redirect) {
        UserAccount me = office();
        if (!platform.mayMake(me, kind)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        // The institution is always the admin's own. Nothing the form sends can change it.
        Institution mine = me.getInstitution();
        String who = trimmed(name);
        String mail = trimmed(email).toLowerCase(Locale.ENGLISH);
        String pass = password == null ? "" : password;

        String problem = null;
        if (!mail.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+") || mail.length() > 160) {
            problem = "That email does not look right.";
        } else if (accounts.existsByEmailIgnoreCase(mail) || registration.emailTaken(mail)) {
            problem = "There is already a login or a registration with this email.";
        } else if (!pass.isEmpty() && (pass.length() < 10 || pass.length() > 72)) {
            problem = "Use at least 10 characters for the password, or leave it empty and one is made.";
        } else if (who.length() > 120) {
            problem = "Keep the name under 120 characters.";
        } else if (kind.isMember()) {
            if (who.isEmpty()) {
                problem = "Give the member's full name.";
            } else if (!mine.isActive()) {
                problem = "Your institution is closed to new members. Ask the platform team to open it.";
            } else if (programmeId == null || programmes.findById(programmeId).isEmpty()) {
                problem = "Choose the member's programme.";
            } else if (!registration.yearAllowed(batchYear)) {
                problem = "Give the batch year: a year of graduation that has passed.";
            } else if (trimmed(city).isEmpty() || trimmed(city).length() > 80 || trimmed(country).length() > 80 || trimmed(rollNumber).length() > 40) {
                problem = "Give the member's city, and keep the city, country and roll number short.";
            }
        }
        if (problem != null) {
            Map<String, Object> draft = new LinkedHashMap<>();   // what was typed comes back, all but the password
            draft.put("kind", kind.name());
            draft.put("name", who);
            draft.put("email", trimmed(email));
            draft.put("programme", programmeId);
            draft.put("batchYear", batchYear);
            draft.put("rollNumber", trimmed(rollNumber));
            draft.put("city", trimmed(city));
            draft.put("country", trimmed(country));
            redirect.addFlashAttribute("draft", draft);
            redirect.addFlashAttribute("notice", problem + " Nothing was made.");
            return "redirect:/admin/logins#new";
        }

        String made;
        String owner;
        if (kind.isMember()) {
            made = pass.isEmpty() ? PlatformService.newPassword() : pass;
            RegistrationForm form = new RegistrationForm();
            form.setFullName(who);
            form.setInstitutionId(mine.getId());
            form.setProgrammeId(programmeId);
            form.setBatchYear(batchYear);
            form.setRollNumber(trimmed(rollNumber).isEmpty() ? "Not on record" : trimmed(rollNumber));
            form.setEmail(mail);
            form.setCity(trimmed(city));
            form.setCountry(trimmed(country).isEmpty() ? "India" : trimmed(country));
            form.setPassword(made);
            registration.addApproved(form);
            log.record("Created a member login", mail + " for " + mine.getShortName());
            owner = who + ", alumnus of " + mine.getName();
        } else {
            made = platform.createAdmin(mine, who, mail, pass, kind.getPrivileges());
            owner = mine.getName() + ": " + kind.getLabel();
        }
        redirect.addFlashAttribute("credentials", Map.of("email", mail, "password", made, "for", owner));
        return "redirect:/admin/logins?show=" + (kind.isMember() ? "members" : "desks") + "&q=" + URLEncoder.encode(mail, StandardCharsets.UTF_8);
    }

    /** The login to act on, if this admin may: otherwise the answer is the same "not allowed" whatever the reason. */
    private UserAccount within(UserAccount me, Long id) {
        UserAccount target = accounts.findById(id).orElse(null);
        if (!platform.mayManage(me, target)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        return target;
    }

    @PostMapping("/{id}/reset")
    public String reset(@PathVariable("id") Long id, @RequestParam(name = "back", required = false) String back, RedirectAttributes redirect) {
        UserAccount me = office();
        UserAccount target = within(me, id);
        String pass = platform.resetAnyPassword(target.getId());
        redirect.addFlashAttribute("credentials", Map.of("email", target.getEmail(), "password", pass, "for", describe(target)));
        return "redirect:" + safeBack(back);
    }

    @PostMapping("/{id}/toggle")
    public String toggle(@PathVariable("id") Long id, @RequestParam(name = "back", required = false) String back, RedirectAttributes redirect) {
        UserAccount me = office();
        UserAccount target = within(me, id);
        try {
            boolean on = platform.toggleLogin(target.getId(), me.getId());
            redirect.addFlashAttribute("notice", on ? target.getEmail() + " is switched on and can sign in again."
                    : target.getEmail() + " is suspended. It cannot sign in, on the website or in the app.");
        } catch (IllegalStateException e) {
            redirect.addFlashAttribute("notice", e.getMessage() + " Nothing was changed.");
        }
        return "redirect:" + safeBack(back);
    }

    private static String describe(UserAccount a) {
        String where = a.getInstitution() == null ? "" : a.getInstitution().getName();
        if (a.getRole() == Role.ADMIN) {
            return where + ": office desk";
        }
        return (a.getAlumnus() == null ? "a member" : a.getAlumnus().getFullName()) + (where.isEmpty() ? "" : ", alumnus of " + where);
    }

    /** Only the list itself, with its own filters, is followed back to. */
    private static String safeBack(String back) {
        return back != null && back.matches("/admin/logins(\\?[A-Za-z0-9=&%+._@-]*)?") ? back : "/admin/logins";
    }
}
