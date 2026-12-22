package org.institute.alumni.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.util.Map;
import org.institute.alumni.config.GoogleSignIn;
import org.institute.alumni.config.Phones;
import org.institute.alumni.config.Site;
import org.institute.alumni.repository.InstitutionRepository;
import org.institute.alumni.repository.ProgrammeRepository;
import org.institute.alumni.service.RegistrationForm;
import org.institute.alumni.service.RegistrationService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.validation.Validator;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class AuthController {

    /** What to say on the sign-in page when a Google sign-in did not end in a sign-in. */
    private static final Map<String, String> GOOGLE_NOTES = Map.of(
            "off", "Google sign-in is not switched on for this site yet. Please sign in with your email or mobile number.",
            "unverified", "Google did not confirm an email address for that account, so it cannot be used to sign in here.",
            "password", "This login signs in with its password only.",
            "failed", "The Google sign-in did not finish. Please try again.");

    /** What to say on the sign-in page when a code could not be sent to a mobile number. */
    private static final Map<String, String> OTP_NOTES = Map.of(
            "number", "Give a 10-digit mobile number, or start with + and your country code.",
            "unknown", "That number is not on any member's account. Register first, or sign in with your email and add the number on your Account page.",
            "off", "Signing in with a code is not switched on for this site yet. Please sign in with your email and password.",
            "failed", "The code could not be sent just now. Please try again, or sign in with your email and password.");

    @org.springframework.beans.factory.annotation.Autowired
    private org.institute.alumni.service.CustomFields extras;

    @org.springframework.beans.factory.annotation.Autowired
    private org.institute.alumni.service.SignInSettings settings;
    @org.springframework.beans.factory.annotation.Autowired
    private org.institute.alumni.config.SiteSignIn signIn;
    @org.springframework.beans.factory.annotation.Autowired
    private org.institute.alumni.repository.UserAccountRepository accounts;
    @org.springframework.beans.factory.annotation.Autowired
    private org.institute.alumni.service.OfficeLog log;

    /** How long a number confirmed with a code stays good for registering with it. */
    private static final long VERIFIED_FOR = 30 * 60_000L;

    /** The number this visitor confirmed with a code a short while ago and may register with, if there is one. */
    private static String verifiedMobile(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null || !(session.getAttribute(OtpController.VERIFIED) instanceof String mobile)) {
            return null;
        }
        if (!(session.getAttribute(OtpController.VERIFIED_AT) instanceof Long at) || System.currentTimeMillis() - at > VERIFIED_FOR) {
            session.removeAttribute(OtpController.VERIFIED);
            session.removeAttribute(OtpController.VERIFIED_AT);
            return null;
        }
        return mobile;
    }

    private final RegistrationService registration;
    private final ProgrammeRepository programmes;
    private final InstitutionRepository institutions;
    private final Site site;
    private final GoogleSignIn google;
    private final Validator validator;
    private final org.institute.alumni.service.OtpService otp;

    public AuthController(RegistrationService registration, ProgrammeRepository programmes,
            InstitutionRepository institutions, Site site, GoogleSignIn google, Validator validator,
            org.institute.alumni.service.OtpService otp) {
        this.otp = otp;
        this.registration = registration;
        this.programmes = programmes;
        this.institutions = institutions;
        this.site = site;
        this.google = google;
        this.validator = validator;
    }

    @GetMapping("/login")
    public String login(@RequestParam(name = "google", required = false) String googleNote,
            @RequestParam(name = "otp", required = false) String otpNote,
            @RequestParam(name = "mobile", required = false) String mobileFirst, Model model) {
        if (site.isSignedIn()) {
            return site.isSuper() ? "redirect:/super" : site.isAdmin() ? "redirect:/admin" : "redirect:/account";
        }
        model.addAttribute("googleOn", google.isOn());
        model.addAttribute("googleNote", googleNote == null ? null : GOOGLE_NOTES.get(googleNote));
        model.addAttribute("otpNote", otpNote == null ? null : OTP_NOTES.get(otpNote));
        model.addAttribute("otpOnScreen", otp.isOnScreen());
        model.addAttribute("codeOn", otp.isAvailable());
        // "Use my mobile number" on the registration page opens this page on the mobile tab.
        model.addAttribute("mobileFirst", mobileFirst != null);
        model.addAttribute("openJoin", otp.isOpenToNewNumbers());
        return "login";
    }

    /** The visitor Google has confirmed and who is filling in the rest of the form, if there is one. */
    private static GoogleSignIn.Signup fromGoogle(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        return session != null && session.getAttribute(GoogleSignIn.SIGNUP) instanceof GoogleSignIn.Signup s ? s : null;
    }

    private void lists(Model model, GoogleSignIn.Signup fromGoogle) {
        model.addAttribute("programmes", programmes.findAllByOrderByCodeAsc());
        model.addAttribute("institutions", institutions.findByActiveTrueOrderByNameAsc());
        // What each institution asks on top of the standard questions.
        model.addAttribute("extraFields", extras.atRegistration());
        if (!model.containsAttribute("extraValues")) {
            model.addAttribute("extraValues", Map.of());
            model.addAttribute("extraErrors", Map.of());
        }
        model.addAttribute("googleOn", google.isOn());
        model.addAttribute("fromGoogle", fromGoogle);
        model.addAttribute("codeSignIn", otp.isAvailable());
        model.addAttribute("openJoin", settings.openJoin());
    }

    @GetMapping("/register")
    public String registerForm(Model model, HttpServletRequest request) {
        GoogleSignIn.Signup fromGoogle = fromGoogle(request);
        if (!model.containsAttribute("form")) {
            RegistrationForm form = new RegistrationForm();
            if (fromGoogle != null) {
                form.setFullName(fromGoogle.name());
                form.setEmail(fromGoogle.email());
            }
            if (verifiedMobile(request) != null) {
                form.setMobile(verifiedMobile(request));
                form.setCountry("India");
            }
            model.addAttribute("form", form);
        }
        model.addAttribute("verifiedMobile", verifiedMobile(request));
        lists(model, fromGoogle);
        return "register";
    }

    /** "Use a different email": forget the Google account and show the plain form. */
    @PostMapping("/register/plain")
    public String withoutGoogle(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.removeAttribute(GoogleSignIn.SIGNUP);
            session.removeAttribute(OtpController.VERIFIED);
            session.removeAttribute(OtpController.VERIFIED_AT);
        }
        return "redirect:/register";
    }

    @PostMapping("/register")
    public String register(@ModelAttribute("form") RegistrationForm form, BindingResult errors, Model model,
            @RequestParam Map<String, String> sent, HttpServletRequest request,
            jakarta.servlet.http.HttpServletResponse response, RedirectAttributes redirect)
            throws java.io.IOException, jakarta.servlet.ServletException {
        GoogleSignIn.Signup fromGoogle = fromGoogle(request);
        String verified = verifiedMobile(request);
        if (verified != null) {
            // The number its owner confirmed with a code, whatever the form sent.
            form.setMobile(verified);
        }
        if (fromGoogle != null) {
            // The email Google confirmed, whatever the form sent; and no password, because Google is the sign-in.
            form.setEmail(fromGoogle.email());
            form.setPassword(null);
        }
        validator.validate(form, errors);

        if (!errors.hasFieldErrors("batchYear") && !registration.yearAllowed(form.getBatchYear())) {
            errors.rejectValue("batchYear", "year", "That batch has not graduated yet");
        }
        if (!errors.hasFieldErrors("email") && registration.emailTaken(form.getEmail())) {
            errors.rejectValue("email", "taken", "There is already a registration with this email. Try signing in.");
        }
        if (!errors.hasFieldErrors("institutionId") && institutions.findById(form.getInstitutionId()).filter(i -> i.isActive()).isEmpty()) {
            errors.rejectValue("institutionId", "unknown", "Choose a college or school from the list");
        }
        String mobile = null;
        if (form.getMobile() != null && !form.getMobile().isBlank() && !errors.hasFieldErrors("mobile")) {
            mobile = Phones.normalise(form.getMobile());
            if (mobile == null) {
                errors.rejectValue("mobile", "format", "Give a 10-digit mobile number, or start with + and your country code");
            } else if (registration.mobileTaken(mobile)) {
                errors.rejectValue("mobile", "taken", "There is already a registration with this mobile number. Try signing in.");
            }
        }
        if (fromGoogle == null) {
            String password = form.getPassword();
            if (password == null || password.isBlank()) {
                // No password is fine for a member who will sign in with a code sent to the mobile number.
                if (mobile == null || errors.hasFieldErrors("mobile") || !otp.isAvailable()) {
                    errors.rejectValue("password", "blank", otp.isAvailable()
                            ? "Choose a password, or give a mobile number and sign in with a code"
                            : "Choose a password");
                }
            } else if (password.length() < 10 || password.length() > 72) {
                errors.rejectValue("password", "size", "Use at least 10 characters");
            }
        }
        // The chosen institution's own questions, checked with the rest.
        java.util.List<org.institute.alumni.domain.CustomField> asked = java.util.List.of();
        org.institute.alumni.service.CustomFields.Checked checked = null;
        if (!errors.hasFieldErrors("institutionId")) {
            asked = extras.atRegistration(institutions.findById(form.getInstitutionId()).orElse(null));
            checked = extras.check(asked, sent);
        }
        if (errors.hasErrors() || (checked != null && !checked.ok())) {
            Map<String, String> typed = new java.util.LinkedHashMap<>();
            sent.forEach((name, value) -> { if (name.startsWith("extra_")) { typed.put(name, value); } });
            model.addAttribute("extraValues", typed);
            model.addAttribute("extraErrors", checked == null ? Map.of() : checked.errors());
            model.addAttribute("verifiedMobile", verified);
            lists(model, fromGoogle);
            return "register";
        }
        org.institute.alumni.domain.Alumnus made = registration.register(form);
        if (checked != null) {
            extras.save(made, asked, checked);
        }
        if (fromGoogle != null) {
            request.getSession().removeAttribute(GoogleSignIn.SIGNUP);
        }
        if (verified != null) {
            request.getSession().removeAttribute(OtpController.VERIFIED);
            request.getSession().removeAttribute(OtpController.VERIFIED_AT);
        }
        // Open demo: someone whose number or Google email has just been confirmed is let in at once.
        // Anywhere else, and for a plain form, the office checks the registration first.
        boolean confirmed = fromGoogle != null || (verified != null && verified.equals(mobile));
        if (confirmed && settings.openJoin()) {
            registration.approve(made.getId());
            log.record("Joined without waiting (open demo)", made.getFullName() + ", by "
                    + (fromGoogle != null ? "Google" : "mobile code"));
            signIn.signIn(request, response, accounts.findByAlumnus(made).orElseThrow());
            return null;
        }
        redirect.addFlashAttribute("registered", true);
        redirect.addFlashAttribute("registeredWithGoogle", fromGoogle != null);
        return "redirect:/register";
    }
}
