package org.institute.alumni.web;

import jakarta.validation.Valid;
import org.institute.alumni.domain.Alumnus;
import org.institute.alumni.repository.AlumnusRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class AccountController {

    private final CurrentAlumnus current;
    private final AlumnusRepository alumni;

    public AccountController(CurrentAlumnus current, AlumnusRepository alumni) {
        this.current = current;
        this.alumni = alumni;
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    @GetMapping("/account")
    public String account(Model model) {
        Alumnus a = current.get().orElse(null);
        model.addAttribute("a", a);
        if (a != null && !model.containsAttribute("form")) {
            AccountForm form = new AccountForm();
            form.setCity(a.getCity());
            form.setCountry(a.getCountry());
            form.setRoleTitle(a.getRoleTitle());
            form.setCompany(a.getCompany());
            form.setHostel(a.getHostel());
            form.setPhone(a.getPhone());
            form.setBio(a.getBio());
            form.setShowEmail(a.isShowEmail());
            form.setShowPhone(a.isShowPhone());
            model.addAttribute("form", form);
        }
        return "account";
    }

    @PostMapping("/account")
    public String save(@Valid @ModelAttribute("form") AccountForm form, BindingResult errors, Model model,
            RedirectAttributes redirect) {
        Alumnus a = current.get().orElse(null);
        if (a == null) {
            return "redirect:/account";
        }
        if (errors.hasErrors()) {
            model.addAttribute("a", a);
            return "account";
        }
        a.setCity(form.getCity().trim());
        a.setCountry(form.getCountry().trim());
        a.setRoleTitle(blankToNull(form.getRoleTitle()));
        a.setCompany(blankToNull(form.getCompany()));
        a.setHostel(blankToNull(form.getHostel()));
        a.setPhone(blankToNull(form.getPhone()));
        a.setBio(blankToNull(form.getBio()));
        a.setShowEmail(form.isShowEmail());
        a.setShowPhone(form.isShowPhone());
        alumni.save(a);
        redirect.addFlashAttribute("notice", "Saved. Your profile and privacy choices are up to date.");
        return "redirect:/account";
    }
}
