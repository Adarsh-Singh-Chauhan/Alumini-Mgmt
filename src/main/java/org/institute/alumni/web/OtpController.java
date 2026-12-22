package org.institute.alumni.web;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import org.institute.alumni.config.Phones;
import org.institute.alumni.config.Site;
import org.institute.alumni.config.SiteSignIn;
import org.institute.alumni.service.OtpService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * Sign in with a mobile number and a code, no password. The number being signed in is kept in the session,
 * so a code can only be typed in by the browser that asked for it.
 */
@Controller
public class OtpController {

    static final String MOBILE = "otpMobile";
    static final String SHOWN = "otpShown";
    static final String HOW = "otpHow";
    static final String NEW = "otpNew";
    /** A number its owner has just confirmed with a code and that is on no account yet: they may register with it. */
    public static final String VERIFIED = "verifiedMobile";
    public static final String VERIFIED_AT = "verifiedMobileAt";

    private final OtpService otp;
    private final SiteSignIn signIn;
    private final Site site;

    public OtpController(OtpService otp, SiteSignIn signIn, Site site) {
        this.otp = otp;
        this.signIn = signIn;
        this.site = site;
    }

    private static void forget(HttpSession session) {
        session.removeAttribute(MOBILE);
        session.removeAttribute(SHOWN);
        session.removeAttribute(HOW);
        session.removeAttribute(NEW);
    }

    /** Asks for a code and remembers on the session how it went. Returns where to go next. */
    private String ask(HttpServletRequest request, String mobile) {
        HttpSession session = request.getSession();
        OtpService.Asked asked = otp.ask(mobile, request.getRemoteAddr());
        session.setAttribute(NEW, asked.newHere());
        switch (asked.how()) {
            case OFF:
                forget(session);
                return "redirect:/login?otp=off";
            case UNKNOWN:
                // In the demo the code would be on the screen, so there is nothing to hide: say it plainly.
                // With real SMS, a stranger must not learn which numbers are registered: carry on as if sent.
                if (otp.isOnScreen()) {
                    forget(session);
                    return "redirect:/login?otp=unknown";
                }
                session.setAttribute(MOBILE, mobile);
                session.setAttribute(HOW, "sms");
                session.removeAttribute(SHOWN);
                return "redirect:/login/otp";
            case TOO_SOON:
                session.setAttribute(MOBILE, mobile);
                return "redirect:/login/otp?wait";
            case TOO_MANY:
                session.setAttribute(MOBILE, mobile);
                return "redirect:/login/otp?limit";
            case FAILED:
                forget(session);
                return "redirect:/login?otp=failed";
            case ON_SCREEN:
                session.setAttribute(MOBILE, mobile);
                session.setAttribute(HOW, "screen");
                session.setAttribute(SHOWN, asked.code());
                return "redirect:/login/otp";
            case SMS:
            default:
                session.setAttribute(MOBILE, mobile);
                session.setAttribute(HOW, "sms");
                session.removeAttribute(SHOWN);
                return "redirect:/login/otp";
        }
    }

    @PostMapping("/login/otp")
    public String send(@RequestParam(name = "mobile", required = false) String typed, HttpServletRequest request) {
        String mobile = Phones.normalise(typed);
        if (mobile == null) {
            return "redirect:/login?otp=number";
        }
        return ask(request, mobile);
    }

    @PostMapping("/login/otp/again")
    public String again(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        String mobile = session == null ? null : (String) session.getAttribute(MOBILE);
        if (mobile == null) {
            return "redirect:/login";
        }
        return ask(request, mobile);
    }

    @GetMapping("/login/otp")
    public String form(HttpServletRequest request, Model model) {
        if (site.isSignedIn()) {
            return "redirect:/account";
        }
        HttpSession session = request.getSession(false);
        String mobile = session == null ? null : (String) session.getAttribute(MOBILE);
        if (mobile == null) {
            return "redirect:/login";
        }
        model.addAttribute("number", masked(mobile));
        model.addAttribute("onScreen", "screen".equals(session.getAttribute(HOW)));
        model.addAttribute("shown", spaced((String) session.getAttribute(SHOWN)));
        model.addAttribute("minutes", OtpService.LIFE.toMinutes());
        model.addAttribute("newHere", Boolean.TRUE.equals(session.getAttribute(NEW)));
        return "otp";
    }

    @PostMapping("/login/otp/verify")
    public String verify(@RequestParam(name = "code", required = false) String code, HttpServletRequest request,
            HttpServletResponse response) throws IOException, ServletException {
        HttpSession session = request.getSession(false);
        String mobile = session == null ? null : (String) session.getAttribute(MOBILE);
        if (mobile == null) {
            return "redirect:/login";
        }
        OtpService.Checked checked = otp.check(mobile, code);
        switch (checked.result()) {
            case WRONG:
                return "redirect:/login/otp?wrong=" + checked.triesLeft();
            case SPENT:
                session.removeAttribute(SHOWN);
                return "redirect:/login/otp?spent";
            case NEW:
                // The number is its owner's and is on no account: on to the registration form, with the number kept.
                forget(session);
                session.setAttribute(VERIFIED, mobile);
                session.setAttribute(VERIFIED_AT, System.currentTimeMillis());
                return "redirect:/register";
            case RIGHT:
            default:
                forget(session);
                if (!checked.account().isEnabled()) {
                    return "redirect:/login?pending";
                }
                signIn.signIn(request, response, checked.account());
                return null;
        }
    }

    /** "+91 ••••• •2012": enough to recognise the number, not enough to read it off someone's screen. */
    static String masked(String mobile) {
        if (mobile == null || mobile.length() < 6) {
            return "";
        }
        String last = mobile.substring(mobile.length() - 4);
        String start = mobile.startsWith("+91") && mobile.length() == 13 ? "+91 " : mobile.substring(0, 3) + " ";
        return start + "\u2022\u2022\u2022\u2022\u2022 \u2022" + last;
    }

    private static String spaced(String code) {
        return code == null || code.length() != 6 ? code : code.substring(0, 3) + " " + code.substring(3);
    }
}
