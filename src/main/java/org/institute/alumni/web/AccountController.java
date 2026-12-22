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

    private final CurrentAlumnus current;
    private final AlumnusRepository alumni;
    private final UserAccountRepository accounts;

    public AccountController(CurrentAlumnus current, AlumnusRepository alumni, UserAccountRepository accounts) {
        this.current = current;
        this.alumni = alumni;
        this.accounts = accounts;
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
        if (errors.hasErrors()) {
            model.addAttribute("a", a);
            return "account";
        }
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
