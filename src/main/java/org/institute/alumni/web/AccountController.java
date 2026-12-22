package org.institute.alumni.web;

import jakarta.validation.Valid;
import org.institute.alumni.domain.Alumnus;
import org.institute.alumni.config.Phones;
import org.institute.alumni.domain.UserAccount;
import org.institute.alumni.repository.AlumnusRepository;
import org.institute.alumni.repository.UserAccountRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class AccountController {

    @org.springframework.beans.factory.annotation.Autowired
    private org.institute.alumni.service.CustomFields extras;

    private final CurrentAlumnus current;
    private final AlumnusRepository alumni;
    private final UserAccountRepository accounts;

    public AccountController(CurrentAlumnus current, AlumnusRepository alumni, UserAccountRepository accounts) {
        this.current = current;
        this.alumni = alumni;
        this.accounts = accounts;
    }

    /** The member's institution's own questions, with what the member answered or has just typed. */
    private void extrasInto(Model model, Alumnus a, java.util.Map<String, String> typed, java.util.Map<String, String> errors) {
        model.addAttribute("extraFields", extras.active(a.getInstitution()));
        model.addAttribute("extraValues", typed != null ? typed : extras.answersOf(a));
        model.addAttribute("extraErrors", errors != null ? errors : java.util.Map.of());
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
        if (a != null) {
            extrasInto(model, a, null, null);
        }
        return "account";
    }

    @PostMapping("/account")
    public String save(@Valid @ModelAttribute("form") AccountForm form, BindingResult errors, Model model,
            @org.springframework.web.bind.annotation.RequestParam java.util.Map<String, String> sent, RedirectAttributes redirect) {
        Alumnus a = current.get().orElse(null);
        if (a == null) {
            return "redirect:/account";
        }
        // The phone number is also a way to sign in, so it must be a real number and nobody else's.
        UserAccount account = accounts.findByAlumnus(a).orElse(null);
        String mobile = null;
        if (form.getPhone() != null && !form.getPhone().isBlank() && !errors.hasFieldErrors("phone")) {
            mobile = Phones.normalise(form.getPhone());
            if (mobile == null) {
                errors.rejectValue("phone", "format", "Give a 10-digit mobile number, or start with + and your country code");
            } else {
                Long mine = account == null ? null : account.getId();
                if (accounts.findByMobile(mobile).filter(other -> !other.getId().equals(mine)).isPresent()) {
                    errors.rejectValue("phone", "taken", "Another member already signs in with this number");
                }
            }
        }
        java.util.List<org.institute.alumni.domain.CustomField> asked = extras.active(a.getInstitution());
        org.institute.alumni.service.CustomFields.Checked checked = extras.check(asked, sent);
        if (errors.hasErrors() || !checked.ok()) {
            java.util.Map<String, String> typed = new java.util.LinkedHashMap<>();
            sent.forEach((name, value) -> { if (name.startsWith("extra_")) { typed.put(name, value); } });
            model.addAttribute("a", a);
            extrasInto(model, a, typed, checked.errors());
            return "account";
        }
        extras.save(a, asked, checked);
        a.setCity(form.getCity().trim());
        a.setCountry(form.getCountry().trim());
        a.setRoleTitle(blankToNull(form.getRoleTitle()));
        a.setCompany(blankToNull(form.getCompany()));
        a.setHostel(blankToNull(form.getHostel()));
        a.setPhone(Phones.pretty(mobile));
        if (account != null) {
            account.setMobile(mobile);
            accounts.save(account);
        }
        a.setBio(blankToNull(form.getBio()));
        a.setShowEmail(form.isShowEmail());
        a.setShowPhone(form.isShowPhone());
        alumni.save(a);
        redirect.addFlashAttribute("notice", "Saved. Your profile and privacy choices are up to date.");
        return "redirect:/account";
    }
}
