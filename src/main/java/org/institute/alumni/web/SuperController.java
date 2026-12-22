package org.institute.alumni.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.institute.alumni.domain.Institution;
import org.institute.alumni.domain.Privilege;
import org.institute.alumni.domain.Role;
import org.institute.alumni.domain.UserAccount;
import org.institute.alumni.repository.AlumnusRepository;
import org.institute.alumni.repository.InstitutionRepository;
import org.institute.alumni.repository.UserAccountRepository;
import org.institute.alumni.service.PlatformService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * The platform team's console. Only the super admin gets here (Spring Security and PrivilegeGuard both check).
 * From here: add colleges and schools, give each an admin login, and decide what each admin may do.
 */
@Controller
@RequestMapping("/super")
public class SuperController {

    /** A new institution and its first admin, in one form. */
    public static class InstitutionForm {
        @NotBlank(message = "Give the institution's full name") @Size(max = 140)
        private String name;
        @NotBlank(message = "Give a short name, such as YIT") @Size(max = 20)
        private String shortName;
        @NotNull
        private Institution.Kind kind = Institution.Kind.COLLEGE;
        @Size(max = 80) private String city;
        @Size(max = 80) private String state;
        @Size(max = 120) private String adminName;
        @NotBlank(message = "Give the admin's email") @Email(message = "That does not look like an email address") @Size(max = 160)
        private String adminEmail;
        @Size(max = 72, message = "At most 72 characters")
        private String adminPassword;
        private Set<Privilege> privileges = EnumSet.of(Privilege.MEMBERS, Privilege.POSTS, Privilege.EVENTS, Privilege.REPORTS);

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getShortName() { return shortName; }
        public void setShortName(String shortName) { this.shortName = shortName; }
        public Institution.Kind getKind() { return kind; }
        public void setKind(Institution.Kind kind) { this.kind = kind; }
        public String getCity() { return city; }
        public void setCity(String city) { this.city = city; }
        public String getState() { return state; }
        public void setState(String state) { this.state = state; }
        public String getAdminName() { return adminName; }
        public void setAdminName(String adminName) { this.adminName = adminName; }
        public String getAdminEmail() { return adminEmail; }
        public void setAdminEmail(String adminEmail) { this.adminEmail = adminEmail; }
        public String getAdminPassword() { return adminPassword; }
        public void setAdminPassword(String adminPassword) { this.adminPassword = adminPassword; }
        public Set<Privilege> getPrivileges() { return privileges; }
        public void setPrivileges(Set<Privilege> privileges) { this.privileges = privileges == null ? EnumSet.noneOf(Privilege.class) : privileges; }
    }

    /** One line per institution on the console. */
    public record Row(Institution institution, long members, long waiting, List<UserAccount> admins) {
        public Institution getInstitution() { return institution; }
        public long getMembers() { return members; }
        public long getWaiting() { return waiting; }
        public List<UserAccount> getAdmins() { return admins; }
    }

    private final InstitutionRepository institutions;
    private final UserAccountRepository accounts;
    private final AlumnusRepository alumni;
    private final PlatformService platform;

    public SuperController(InstitutionRepository institutions, UserAccountRepository accounts, AlumnusRepository alumni, PlatformService platform) {
        this.institutions = institutions;
        this.accounts = accounts;
        this.alumni = alumni;
        this.platform = platform;
    }

    private Row row(Institution i) {
        return new Row(i, alumni.countByApprovedTrueAndInstitution(i), alumni.countByApprovedFalseAndInstitution(i),
                accounts.findByRoleAndInstitutionOrderByEmailAsc(Role.ADMIN, i));
    }

    @GetMapping
    public String console(Model model) {
        List<Row> rows = institutions.findAllByOrderByNameAsc().stream().map(this::row).toList();
        model.addAttribute("rows", rows);
        model.addAttribute("countInstitutions", rows.size());
        model.addAttribute("countAdmins", accounts.countByRole(Role.ADMIN));
        model.addAttribute("countMembers", alumni.countByApprovedTrue());
        model.addAttribute("countWaiting", alumni.countByApprovedFalse());
        model.addAttribute("privileges", Privilege.values());
        return "super/console";
    }

    @GetMapping("/institutions/new")
    public String newForm(Model model) {
        if (!model.containsAttribute("form")) {
            model.addAttribute("form", new InstitutionForm());
        }
        model.addAttribute("kinds", Institution.Kind.values());
        model.addAttribute("privileges", Privilege.values());
        return "super/new";
    }

    @PostMapping("/institutions")
    public String create(@Valid @ModelAttribute("form") InstitutionForm form, BindingResult errors, Model model, RedirectAttributes redirect) {
        if (!errors.hasFieldErrors("adminEmail") && accounts.existsByEmailIgnoreCase(form.getAdminEmail().trim())) {
            errors.rejectValue("adminEmail", "taken", "There is already a login with this email");
        }
        if (form.getAdminPassword() != null && !form.getAdminPassword().isBlank() && form.getAdminPassword().length() < 10) {
            errors.rejectValue("adminPassword", "short", "Use at least 10 characters, or leave it empty to make one");
        }
        if (!errors.hasFieldErrors("shortName") && institutions.findFirstByShortNameIgnoreCase(form.getShortName().trim()).isPresent()) {
            errors.rejectValue("shortName", "taken", "Another institution already uses this short name");
        }
        if (errors.hasErrors()) {
            model.addAttribute("kinds", Institution.Kind.values());
            model.addAttribute("privileges", Privilege.values());
            return "super/new";
        }
        Institution i = platform.createInstitution(form.getName(), form.getShortName(), form.getKind(), form.getCity(), form.getState());
        String pass = platform.createAdmin(i, form.getAdminName(), form.getAdminEmail(), form.getAdminPassword(), form.getPrivileges());
        redirect.addFlashAttribute("credentials", Map.of("email", form.getAdminEmail().trim().toLowerCase(), "password", pass, "for", i.getName()));
        return "redirect:/super/institutions/" + i.getId();
    }

    @GetMapping("/institutions/{id}")
    public String institution(@PathVariable("id") Long id, Model model) {
        Institution i = institutions.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        model.addAttribute("row", row(i));
        model.addAttribute("privileges", Privilege.values());
        model.addAttribute("waitingMembers", alumni.findByApprovedFalseAndInstitutionOrderByCreatedAtDesc(i));
        return "super/institution";
    }

    @PostMapping("/institutions/{id}/toggle")
    public String toggleInstitution(@PathVariable("id") Long id, RedirectAttributes redirect) {
        boolean open = platform.toggleInstitution(id);
        redirect.addFlashAttribute("notice", open ? "The institution is open again: its alumni can register." : "The institution is closed to new registrations.");
        return "redirect:/super/institutions/" + id;
    }

    @PostMapping("/institutions/{id}/admins")
    public String addAdmin(@PathVariable("id") Long id, @RequestParam("name") String name, @RequestParam("email") String email,
            @RequestParam(name = "privileges", required = false) Set<Privilege> privileges, RedirectAttributes redirect) {
        Institution i = institutions.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        String clean = email == null ? "" : email.trim();
        if (!clean.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+") || clean.length() > 160) {
            redirect.addFlashAttribute("notice", "That email does not look right. Nothing was created.");
        } else if (accounts.existsByEmailIgnoreCase(clean)) {
            redirect.addFlashAttribute("notice", "There is already a login with this email. Nothing was created.");
        } else {
            String pass = platform.createAdmin(i, name, clean, null, privileges == null ? EnumSet.noneOf(Privilege.class) : privileges);
            redirect.addFlashAttribute("credentials", Map.of("email", clean.toLowerCase(), "password", pass, "for", i.getName()));
        }
        return "redirect:/super/institutions/" + id;
    }

    @PostMapping("/admins/{id}/privileges")
    public String privileges(@PathVariable("id") Long id, @RequestParam(name = "privileges", required = false) Set<Privilege> privileges,
            @RequestParam(name = "back", required = false) String back, RedirectAttributes redirect) {
        platform.setPrivileges(id, privileges == null ? EnumSet.noneOf(Privilege.class) : privileges);
        redirect.addFlashAttribute("notice", "Privileges saved. They apply straight away.");
        return "redirect:" + safeBack(back);
    }

    @PostMapping("/admins/{id}/toggle")
    public String toggleAdmin(@PathVariable("id") Long id, @RequestParam(name = "back", required = false) String back, RedirectAttributes redirect) {
        boolean on = platform.toggleAdmin(id);
        redirect.addFlashAttribute("notice", on ? "The admin login is switched on." : "The admin login is suspended. It cannot sign in or use the admin desk.");
        return "redirect:" + safeBack(back);
    }

    @PostMapping("/admins/{id}/reset")
    public String reset(@PathVariable("id") Long id, @RequestParam(name = "back", required = false) String back, RedirectAttributes redirect) {
        UserAccount a = accounts.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        String pass = platform.resetPassword(id);
        redirect.addFlashAttribute("credentials", Map.of("email", a.getEmail(), "password", pass,
                "for", a.getInstitution() == null ? "" : a.getInstitution().getName()));
        return "redirect:" + safeBack(back);
    }

    /** Every admin login on one page, with what each may do. */
    @GetMapping("/admins")
    public String admins(Model model) {
        Map<String, List<UserAccount>> byInstitution = new LinkedHashMap<>();
        for (UserAccount a : accounts.findByRoleOrderByEmailAsc(Role.ADMIN)) {
            byInstitution.computeIfAbsent(a.getInstitution() == null ? "No institution" : a.getInstitution().getName(), k -> new java.util.ArrayList<>()).add(a);
        }
        model.addAttribute("byInstitution", byInstitution);
        model.addAttribute("privileges", Privilege.values());
        return "super/admins";
    }

    /** Only paths inside the console are followed back to. */
    private static String safeBack(String back) {
        return back != null && back.matches("/super(/[a-z0-9/]*)?") ? back : "/super/admins";
    }
}
