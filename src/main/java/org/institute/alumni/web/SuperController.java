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
import org.institute.alumni.config.Features;
import org.institute.alumni.config.ToolShelf;
import org.institute.alumni.domain.CustomField;
import org.institute.alumni.domain.CustomTool;
import org.institute.alumni.service.CustomFields;
import org.institute.alumni.service.PlatformService;
import org.institute.alumni.service.Slugs;
import org.institute.alumni.service.ToolMaker;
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
    private final CustomFields fields;
    private final ToolMaker maker;
    private final Features features;
    private final ToolShelf shelf;

    public SuperController(InstitutionRepository institutions, UserAccountRepository accounts, AlumnusRepository alumni, PlatformService platform,
            CustomFields fields, ToolMaker maker, Features features, ToolShelf shelf) {
        this.institutions = institutions;
        this.accounts = accounts;
        this.alumni = alumni;
        this.platform = platform;
        this.fields = fields;
        this.maker = maker;
        this.features = features;
        this.shelf = shelf;
    }

    private Row row(Institution i) {
        return new Row(i, alumni.countByApprovedTrueAndInstitution(i), alumni.countByApprovedFalseAndInstitution(i),
                accounts.findByRoleAndInstitutionOrderByEmailAsc(Role.ADMIN, i));
    }

    @org.springframework.beans.factory.annotation.Autowired
    private org.institute.alumni.service.InsightsService insights;

    @GetMapping
    public String console(Model model) {
        List<Row> rows = institutions.findAllByOrderByNameAsc().stream().map(this::row).toList();
        model.addAttribute("rows", rows);
        model.addAttribute("countInstitutions", rows.size());
        model.addAttribute("countAdmins", accounts.countByRole(Role.ADMIN));
        model.addAttribute("countMembers", alumni.countByApprovedTrue());
        model.addAttribute("countWaiting", alumni.countByApprovedFalse());
        model.addAttribute("privileges", Privilege.values());
        model.addAttribute("report", insights.report(null));     // the dashboard: every institution together
        return "super/console";
    }

    /** Analytics for the platform team: the same reports page the offices use, across every institution. */
    @GetMapping("/analytics")
    public String analytics(@RequestParam(name = "institution", required = false) Long institution) {
        return "redirect:/admin/insights" + (institution == null ? "" : "?institution=" + institution);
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

    // ---- Setting an institution up: its details, the sections it gets, and its own questions

    private Institution one(Long id) {
        return institutions.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    @GetMapping("/institutions/{id}/setup")
    public String setup(@PathVariable("id") Long id, Model model) {
        Institution i = one(id);
        model.addAttribute("i", i);
        model.addAttribute("kinds", Institution.Kind.values());
        model.addAttribute("grouped", features.getGrouped());
        model.addAttribute("off", i.getOff());
        model.addAttribute("fields", fields.all(i));
        model.addAttribute("types", CustomField.Type.values());
        model.addAttribute("mostFields", CustomFields.MOST);
        return "super/setup";
    }

    @PostMapping("/institutions/{id}/details")
    public String details(@PathVariable("id") Long id, @RequestParam("name") String name, @RequestParam("shortName") String shortName,
            @RequestParam("kind") Institution.Kind kind, @RequestParam(name = "city", required = false) String city,
            @RequestParam(name = "state", required = false) String state, @RequestParam(name = "welcome", required = false) String welcome,
            RedirectAttributes redirect) {
        Institution i = one(id);
        String n = name == null ? "" : name.trim();
        String sn = shortName == null ? "" : shortName.trim();
        String problem = null;
        if (n.isEmpty() || n.length() > 140) {
            problem = "Give the full name, in at most 140 characters.";
        } else if (sn.isEmpty() || sn.length() > 20) {
            problem = "Give a short name, such as YIT, in at most 20 characters.";
        } else if (institutions.findFirstByShortNameIgnoreCase(sn).filter(other -> !other.getId().equals(i.getId())).isPresent()) {
            problem = "Another institution already uses this short name.";
        } else if ((city != null && city.length() > 80) || (state != null && state.length() > 80)) {
            problem = "Keep the city and the state under 80 characters each.";
        } else if (welcome != null && welcome.trim().length() > 280) {
            problem = "Keep the welcome line under 280 characters.";
        }
        if (problem != null) {
            redirect.addFlashAttribute("notice", problem + " Nothing was changed.");
        } else {
            platform.updateInstitution(id, n, sn, kind, city, state, welcome);
            redirect.addFlashAttribute("notice", "Details saved.");
        }
        return "redirect:/super/institutions/" + id + "/setup";
    }

    /** The form sends the sections that stay on; every other known section is switched off. */
    @PostMapping("/institutions/{id}/features")
    public String sections(@PathVariable("id") Long id, @RequestParam(name = "on", required = false) Set<String> on, RedirectAttributes redirect) {
        one(id);
        Set<String> keep = on == null ? Set.of() : on;
        List<String> off = features.all().stream().map(Features.Feature::key).filter(key -> !keep.contains(key)).toList();
        platform.setFeaturesOff(id, off);
        redirect.addFlashAttribute("notice", off.isEmpty() ? "Every section is on for this institution."
                : off.size() + (off.size() == 1 ? " section is" : " sections are") + " now off for this institution. It applies straight away.");
        return "redirect:/super/institutions/" + id + "/setup#sections";
    }

    @PostMapping("/institutions/{id}/fields")
    public String addField(@PathVariable("id") Long id, @RequestParam("label") String label, @RequestParam("type") CustomField.Type type,
            @RequestParam(name = "required", defaultValue = "false") boolean required, @RequestParam(name = "choices", required = false) String choices,
            @RequestParam(name = "hint", required = false) String hint, @RequestParam(name = "atRegistration", defaultValue = "false") boolean atRegistration,
            @RequestParam(name = "onProfile", defaultValue = "false") boolean onProfile, RedirectAttributes redirect) {
        Institution i = one(id);
        String problem = fields.problem(label, type, choices);
        if (problem == null && fields.all(i).size() >= CustomFields.MOST) {
            problem = "An institution can have " + CustomFields.MOST + " fields of its own.";
        }
        if (problem != null) {
            redirect.addFlashAttribute("notice", problem + " Nothing was added.");
        } else {
            fields.add(i, label, type, required, choices, hint, atRegistration, onProfile);
            redirect.addFlashAttribute("notice", "Field added. Alumni of " + i.getShortName() + " are asked it from now on.");
        }
        return "redirect:/super/institutions/" + id + "/setup#fields";
    }

    @PostMapping("/fields/{id}")
    public String changeField(@PathVariable("id") Long id, @RequestParam("label") String label, @RequestParam("type") CustomField.Type type,
            @RequestParam(name = "required", defaultValue = "false") boolean required, @RequestParam(name = "choices", required = false) String choices,
            @RequestParam(name = "hint", required = false) String hint, @RequestParam(name = "atRegistration", defaultValue = "false") boolean atRegistration,
            @RequestParam(name = "onProfile", defaultValue = "false") boolean onProfile, @RequestParam(name = "order", required = false) Integer order,
            RedirectAttributes redirect) {
        CustomField field;
        try {
            field = fields.find(id);
        } catch (java.util.NoSuchElementException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        String problem = fields.problem(label, type, choices);
        if (problem != null) {
            redirect.addFlashAttribute("notice", problem + " Nothing was changed.");
        } else {
            fields.update(id, label, type, required, choices, hint, atRegistration, onProfile, order);
            redirect.addFlashAttribute("notice", "Field saved.");
        }
        return "redirect:/super/institutions/" + field.getInstitution().getId() + "/setup#fields";
    }

    @PostMapping("/fields/{id}/toggle")
    public String toggleField(@PathVariable("id") Long id, RedirectAttributes redirect) {
        CustomField field = fields.toggle(id);
        redirect.addFlashAttribute("notice", field.isActive() ? "The field is on again." : "The field is off. The answers already given are kept.");
        return "redirect:/super/institutions/" + field.getInstitution().getId() + "/setup#fields";
    }

    @PostMapping("/fields/{id}/remove")
    public String removeField(@PathVariable("id") Long id, RedirectAttributes redirect) {
        Long institution = fields.find(id).getInstitution().getId();
        boolean gone = fields.remove(id);
        redirect.addFlashAttribute("notice", gone ? "Field removed."
                : "Alumni have already answered this one, so it was switched off and its answers kept.");
        return "redirect:/super/institutions/" + institution + "/setup#fields";
    }

    // ---- Tools the platform team makes

    private void makerLists(Model model) {
        model.addAttribute("made", maker.all());
        model.addAttribute("whos", CustomTool.Who.values());
        model.addAttribute("tints", ToolShelf.TINTS);
        model.addAttribute("icons", shelf.getIconNames());
        model.addAttribute("groupNames", shelf.getGroups().stream().map(g -> g.name).filter(n -> !n.equals("Admin")).toList());
        model.addAttribute("allInstitutions", institutions.findAllByOrderByNameAsc());
        model.addAttribute("builtIn", shelf.getAll().stream().filter(t -> !t.made).count());
    }

    @GetMapping("/features")
    public String madeTools(Model model) {
        makerLists(model);
        return "super/features";
    }

    private Institution onlyFor(Long id) {
        return id == null ? null : institutions.findById(id).orElse(null);
    }

    @PostMapping("/features")
    public String makeTool(@RequestParam("name") String name, @RequestParam(name = "groupName", required = false) String groupName,
            @RequestParam(name = "kind", defaultValue = "BOARD") String kind, @RequestParam(name = "blurb", required = false) String blurb,
            @RequestParam(name = "tint", defaultValue = "indigo") String tint, @RequestParam(name = "icon", defaultValue = "list") String icon,
            @RequestParam(name = "who", defaultValue = "MODERATED") CustomTool.Who who,
            @RequestParam(name = "membersOnly", defaultValue = "false") boolean membersOnly,
            @RequestParam(name = "titleLabel", required = false) String titleLabel, @RequestParam(name = "bodyLabel", required = false) String bodyLabel,
            @RequestParam(name = "tagLabel", required = false) String tagLabel, @RequestParam(name = "placeLabel", required = false) String placeLabel,
            @RequestParam(name = "linkLabel", required = false) String linkLabel, @RequestParam(name = "noun", required = false) String noun,
            @RequestParam(name = "onlyFor", required = false) Long onlyFor, RedirectAttributes redirect) {
        String problem = maker.problem(name, Slugs.of(name));
        if (problem == null && maker.all().size() >= 40) {
            problem = "Forty made tools is the most the shelf holds.";
        }
        if (problem != null) {
            redirect.addFlashAttribute("notice", problem + " Nothing was made.");
            return "redirect:/super/features";
        }
        CustomTool tool = maker.make(name, groupName, kind, blurb, tint, icon, who, membersOnly, titleLabel, bodyLabel, tagLabel,
                placeLabel, linkLabel, noun, onlyFor(onlyFor));
        redirect.addFlashAttribute("notice", tool.getName() + " is on the tool shelf now, at /tools/" + tool.getKey() + ".");
        return "redirect:/super/features";
    }

    @PostMapping("/features/{id}")
    public String changeTool(@PathVariable("id") Long id, @RequestParam("name") String name,
            @RequestParam(name = "groupName", required = false) String groupName, @RequestParam(name = "blurb", required = false) String blurb,
            @RequestParam(name = "tint", defaultValue = "indigo") String tint, @RequestParam(name = "icon", defaultValue = "list") String icon,
            @RequestParam(name = "who", defaultValue = "MODERATED") CustomTool.Who who,
            @RequestParam(name = "membersOnly", defaultValue = "false") boolean membersOnly,
            @RequestParam(name = "titleLabel", required = false) String titleLabel, @RequestParam(name = "bodyLabel", required = false) String bodyLabel,
            @RequestParam(name = "tagLabel", required = false) String tagLabel, @RequestParam(name = "placeLabel", required = false) String placeLabel,
            @RequestParam(name = "linkLabel", required = false) String linkLabel, @RequestParam(name = "noun", required = false) String noun,
            @RequestParam(name = "onlyFor", required = false) Long onlyFor, RedirectAttributes redirect) {
        if (name == null || name.isBlank()) {
            redirect.addFlashAttribute("notice", "Give the tool a name. Nothing was changed.");
        } else {
            maker.change(id, name, groupName, blurb, tint, icon, who, membersOnly, titleLabel, bodyLabel, tagLabel, placeLabel, linkLabel, noun, onlyFor(onlyFor));
            redirect.addFlashAttribute("notice", "Tool saved.");
        }
        return "redirect:/super/features";
    }

    @PostMapping("/features/{id}/toggle")
    public String toggleTool(@PathVariable("id") Long id, RedirectAttributes redirect) {
        CustomTool tool = maker.toggle(id);
        redirect.addFlashAttribute("notice", tool.isActive() ? tool.getName() + " is back on the shelf."
                : tool.getName() + " is off the shelf. Its posts are kept.");
        return "redirect:/super/features";
    }

    /** Only paths inside the console are followed back to. */
    private static String safeBack(String back) {
        return back != null && back.matches("/super(/[a-z0-9/]*)?") ? back : "/super/admins";
    }
}
