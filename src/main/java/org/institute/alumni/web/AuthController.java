package org.institute.alumni.web;

import jakarta.validation.Valid;
import org.institute.alumni.config.Site;
import org.institute.alumni.repository.ProgrammeRepository;
import org.institute.alumni.service.RegistrationForm;
import org.institute.alumni.service.RegistrationService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class AuthController {

    private final RegistrationService registration;
    private final ProgrammeRepository programmes;
    private final Site site;
    private org.institute.alumni.repository.InstitutionRepository institutions;

    @org.springframework.beans.factory.annotation.Autowired
    void setInstitutions(org.institute.alumni.repository.InstitutionRepository institutions) {
        this.institutions = institutions;
    }

    public AuthController(RegistrationService registration, ProgrammeRepository programmes, Site site) {
        this.registration = registration;
        this.programmes = programmes;
        this.site = site;
    }

    @GetMapping("/login")
    public String login() {
        if (site.isSignedIn()) {
            return site.isSuper() ? "redirect:/super" : site.isAdmin() ? "redirect:/admin" : "redirect:/account";
        }
        return "login";
    }

    @GetMapping("/register")
    public String registerForm(Model model) {
        if (!model.containsAttribute("form")) {
            model.addAttribute("form", new RegistrationForm());
        }
        model.addAttribute("programmes", programmes.findAllByOrderByCodeAsc());
        model.addAttribute("institutions", institutions.findByActiveTrueOrderByNameAsc());
        return "register";
    }

    @PostMapping("/register")
    public String register(@Valid @ModelAttribute("form") RegistrationForm form, BindingResult errors, Model model,
            RedirectAttributes redirect) {
        if (!errors.hasFieldErrors("batchYear") && !registration.yearAllowed(form.getBatchYear())) {
            errors.rejectValue("batchYear", "year", "That batch has not graduated yet");
        }
        if (!errors.hasFieldErrors("email") && registration.emailTaken(form.getEmail())) {
            errors.rejectValue("email", "taken", "There is already a registration with this email. Try signing in.");
        }
        if (!errors.hasFieldErrors("institutionId") && institutions.findById(form.getInstitutionId()).filter(i -> i.isActive()).isEmpty()) {
            errors.rejectValue("institutionId", "unknown", "Choose a college or school from the list");
        }
        if (errors.hasErrors()) {
            model.addAttribute("programmes", programmes.findAllByOrderByCodeAsc());
            model.addAttribute("institutions", institutions.findByActiveTrueOrderByNameAsc());
            return "register";
        }
        registration.register(form);
        redirect.addFlashAttribute("registered", true);
        return "redirect:/register";
    }
}
