package org.institute.alumni.web;

import java.security.SecureRandom;
import org.institute.alumni.config.Phones;
import org.institute.alumni.service.OfficeLog;
import org.institute.alumni.service.OtpService;
import org.institute.alumni.service.SignInSettings;
import org.institute.alumni.service.SmsSender;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/**
 * The platform team's page for how people sign in: the code sent to a mobile number (demo code, real SMS or
 * off), the Fast2SMS account that sends it, the Google client, and whether a new number or Google account is
 * let in at once. Only the platform team reaches it: everything under /super is theirs.
 *
 * A key or secret typed here is saved and never shown again; the page only says that one is saved. What was
 * changed is written to the activity log, without the values.
 */
@Controller
@RequestMapping("/super/signin")
public class SignInSetupController {

    private static final String PAGE = "redirect:/super/signin";

    private final SignInSettings settings;
    private final SmsSender sms;
    private final OfficeLog log;
    private final SecureRandom random = new SecureRandom();

    public SignInSetupController(SignInSettings settings, SmsSender sms, OfficeLog log) {
        this.settings = settings;
        this.sms = sms;
        this.log = log;
    }

    @GetMapping
    public String page(Model model) {
        model.addAttribute("mode", settings.mode().name());
        model.addAttribute("chosen", settings.chosenMode() == null ? null : settings.chosenMode().name());
        model.addAttribute("demoAllowed", settings.demoAllowed());
        model.addAttribute("demoCode", OtpService.DEMO_CODE);
        model.addAttribute("smsReady", settings.smsReady());
        model.addAttribute("openJoin", settings.openJoin());

        model.addAttribute("keySaved", settings.isSaved(SignInSettings.F2S_KEY));
        model.addAttribute("keyThere", settings.fast2smsKey() != null);
        model.addAttribute("route", settings.fast2smsRoute().name());
        model.addAttribute("otpId", settings.fast2smsOtpId());
        model.addAttribute("sender", settings.fast2smsSender());
        model.addAttribute("messageId", settings.fast2smsMessageId());
        model.addAttribute("fast2smsReady", settings.fast2smsReady());
        model.addAttribute("twilioReady", settings.twilioReady());

        model.addAttribute("googleId", settings.googleClientId());
        model.addAttribute("secretSaved", settings.isSaved(SignInSettings.GOOGLE_SECRET));
        model.addAttribute("secretThere", settings.googleClientSecret() != null);
        model.addAttribute("googleReady", settings.googleReady());
        String site = ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
        model.addAttribute("siteAddress", site);
        model.addAttribute("returnAddress", site + "/login/oauth2/code/google");
        return "super/signin";
    }

    /** How the code is delivered, and whether new people are let in at once. */
    @PostMapping("/code")
    public String code(@RequestParam(name = "mode", required = false) String mode,
            @RequestParam(name = "open", required = false) String open, RedirectAttributes redirect) {
        boolean letIn = open != null;
        if ("SMS".equals(mode) && !settings.smsReady()) {
            redirect.addFlashAttribute("notice", "Real SMS needs the Fast2SMS key first. Save it below, then choose Real SMS.");
            return PAGE + "#sms";
        }
        if ("DEMO".equals(mode) && !settings.demoAllowed()) {
            redirect.addFlashAttribute("notice", "The demo code is locked off on this site (APP_DEMO_OTP_ON_SCREEN is false).");
            return PAGE;
        }
        if (!"DEMO".equals(mode) && !"SMS".equals(mode) && !"OFF".equals(mode)) {
            redirect.addFlashAttribute("notice", "Choose how the code is delivered.");
            return PAGE;
        }
        settings.put(SignInSettings.MODE, mode);
        settings.put(SignInSettings.OPEN, String.valueOf(letIn));
        log.record("Sign-in set-up changed", "Code: " + mode.toLowerCase() + "; new people let in at once: " + (letIn ? "yes" : "no"));
        redirect.addFlashAttribute("notice", "Saved. " + switch (mode) {
            case "DEMO" -> "Every number now signs in with the demo code " + OtpService.DEMO_CODE + ".";
            case "SMS" -> "Codes now go to the phone by SMS and are never shown.";
            default -> "Signing in with a code is switched off.";
        });
        return PAGE;
    }

    private static boolean plain(String s, int most) {
        return s.length() <= most && s.matches("[A-Za-z0-9._~+/=-]*");
    }

    @PostMapping("/fast2sms")
    public String fast2sms(@RequestParam(name = "key", required = false) String key,
            @RequestParam(name = "removeKey", required = false) String removeKey,
            @RequestParam(name = "route", required = false) String route,
            @RequestParam(name = "otpId", required = false) String otpId,
            @RequestParam(name = "sender", required = false) String sender,
            @RequestParam(name = "messageId", required = false) String messageId, RedirectAttributes redirect) {
        String k = key == null ? "" : key.trim();
        String o = otpId == null ? "" : otpId.trim();
        String s = sender == null ? "" : sender.trim();
        String m = messageId == null ? "" : messageId.trim();
        if (!plain(k, 200) || !plain(o, 60) || !plain(s, 12) || !plain(m, 40)) {
            redirect.addFlashAttribute("notice", "That does not look right. A key or id has letters and numbers only, with no spaces.");
            return PAGE + "#sms";
        }
        SignInSettings.Route chosen;
        try {
            chosen = SignInSettings.Route.valueOf(route == null ? "" : route);
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("notice", "Choose how Fast2SMS sends the message.");
            return PAGE + "#sms";
        }
        if (removeKey != null) {
            settings.put(SignInSettings.F2S_KEY, null);
        } else if (!k.isEmpty()) {
            settings.put(SignInSettings.F2S_KEY, k);
        }
        settings.put(SignInSettings.F2S_ROUTE, chosen.name());
        settings.put(SignInSettings.F2S_OTP_ID, o);
        settings.put(SignInSettings.F2S_SENDER, s);
        settings.put(SignInSettings.F2S_MESSAGE, m);
        log.record("Sign-in set-up changed", "Fast2SMS: " + (removeKey != null ? "key removed" : (k.isEmpty() ? "key kept" : "new key"))
                + ", route " + chosen.name().toLowerCase());
        redirect.addFlashAttribute("notice", settings.fast2smsReady()
                ? "Saved. Fast2SMS is ready: press Check the key, then send yourself a test message."
                : (settings.fast2smsKey() == null ? "Saved. Fast2SMS still needs its API key."
                        : "Saved. This way of sending still needs the ids asked for below."));
        return PAGE + "#sms";
    }

    @PostMapping("/fast2sms/check")
    public String check(RedirectAttributes redirect) {
        redirect.addFlashAttribute("trial", sms.balance());
        return PAGE + "#sms";
    }

    /** Sends one real message to a number the platform team gives, to see that the set-up works. */
    @PostMapping("/fast2sms/test")
    public String test(@RequestParam(name = "mobile", required = false) String typed, RedirectAttributes redirect) {
        String mobile = Phones.normalise(typed);
        if (mobile == null) {
            redirect.addFlashAttribute("trial", new SmsSender.Reply(false, "Give a 10-digit mobile number to send the test to."));
            return PAGE + "#sms";
        }
        if (!settings.smsReady()) {
            redirect.addFlashAttribute("trial", new SmsSender.Reply(false, "Save the Fast2SMS key first."));
            return PAGE + "#sms";
        }
        SmsSender.Reply reply = sms.deliver(mobile, String.format("%06d", random.nextInt(1_000_000)));
        log.record("Test SMS sent from sign-in set-up", reply.ok() ? "Accepted by the service" : "Refused by the service");
        redirect.addFlashAttribute("trial", reply);
        return PAGE + "#sms";
    }

    @PostMapping("/google")
    public String google(@RequestParam(name = "clientId", required = false) String clientId,
            @RequestParam(name = "clientSecret", required = false) String clientSecret,
            @RequestParam(name = "remove", required = false) String remove, RedirectAttributes redirect) {
        if (remove != null) {
            settings.put(SignInSettings.GOOGLE_ID, null);
            settings.put(SignInSettings.GOOGLE_SECRET, null);
            log.record("Sign-in set-up changed", "Google client removed");
            redirect.addFlashAttribute("notice", settings.googleReady()
                    ? "Removed. The client the site was started with is in use again."
                    : "Removed. Continue with Google is switched off.");
            return PAGE + "#google";
        }
        String id = clientId == null ? "" : clientId.trim();
        String secret = clientSecret == null ? "" : clientSecret.trim();
        if (!plain(id, 200) || !plain(secret, 200)) {
            redirect.addFlashAttribute("notice", "That does not look right. Copy the client ID and the client secret exactly as Google shows them, with no spaces.");
            return PAGE + "#google";
        }
        if (!id.isEmpty() && !id.endsWith(".apps.googleusercontent.com")) {
            redirect.addFlashAttribute("notice", "A Google client ID ends in .apps.googleusercontent.com. Copy it from the Credentials page in Google Cloud.");
            return PAGE + "#google";
        }
        if (!id.isEmpty()) {
            settings.put(SignInSettings.GOOGLE_ID, id);
        }
        if (!secret.isEmpty()) {
            settings.put(SignInSettings.GOOGLE_SECRET, secret);
        }
        log.record("Sign-in set-up changed", "Google client: " + (id.isEmpty() ? "ID kept" : "new ID") + ", "
                + (secret.isEmpty() ? "secret kept" : "new secret"));
        redirect.addFlashAttribute("notice", settings.googleReady()
                ? "Saved. Continue with Google is on. Try it from the sign-in page in a private window."
                : "Saved. Google still needs both the client ID and the client secret.");
        return PAGE + "#google";
    }
}
