package org.institute.alumni.service;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import org.institute.alumni.config.AppProperties;
import org.institute.alumni.domain.PlatformSetting;
import org.institute.alumni.repository.PlatformSettingRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * How people sign in, as the platform team has set it from the console: how a sign-in code reaches a mobile
 * number, the keys of the SMS service, the Google client, and whether a new number or Google account may join
 * at once. A value saved in the console is used in place of the one the app was started with.
 *
 * The keys are secrets. They are kept in the database, never in the repository, never written to the log and
 * never sent back to a page: the console only says whether one is saved.
 */
@Service
public class SignInSettings implements OtpService.Policy {

    /** The Fast2SMS route a code goes out by. */
    public enum Route {
        /** Quick SMS: needs only the API key; the message is plain text. */
        QUICK,
        /** The OTP API: needs the id of an OTP template made in the Fast2SMS dashboard. */
        OTP,
        /** A DLT template: needs the approved sender id and the message id. */
        DLT
    }

    public static final String MODE = "code.mode";
    public static final String OPEN = "join.open";
    public static final String F2S_KEY = "fast2sms.key";
    public static final String F2S_ROUTE = "fast2sms.route";
    public static final String F2S_OTP_ID = "fast2sms.otp-id";
    public static final String F2S_SENDER = "fast2sms.sender";
    public static final String F2S_MESSAGE = "fast2sms.message-id";
    public static final String GOOGLE_ID = "google.client-id";
    public static final String GOOGLE_SECRET = "google.client-secret";

    private final PlatformSettingRepository store;
    private final AppProperties props;
    /** Everything saved, read once and replaced whole when something changes. */
    private volatile Map<String, String> kept;

    public SignInSettings(PlatformSettingRepository store, AppProperties props) {
        this.store = store;
        this.props = props;
    }

    private Map<String, String> all() {
        Map<String, String> map = kept;
        if (map == null) {
            map = new HashMap<>();
            for (PlatformSetting one : store.findAll()) {
                if (filled(one.getContent())) {
                    map.put(one.getName(), one.getContent());
                }
            }
            kept = Map.copyOf(map);
            map = kept;
        }
        return map;
    }

    private static boolean filled(String s) {
        return s != null && !s.isBlank();
    }

    /** The value saved in the console under this name, or null. */
    public String saved(String name) {
        return all().get(name);
    }

    public boolean isSaved(String name) {
        return filled(saved(name));
    }

    /** Saves a value. A blank one removes what was saved, so the value the app was started with applies again. */
    @Transactional
    public void put(String name, String value) {
        String clean = value == null ? "" : value.trim();
        if (clean.isEmpty()) {
            store.findById(name).ifPresent(store::delete);
        } else {
            PlatformSetting one = store.findById(name).orElseGet(() -> new PlatformSetting(name, clean));
            one.setContent(clean);
            store.save(one);
        }
        kept = null;
    }

    private String either(String name, String atStart) {
        String saved = saved(name);
        return filled(saved) ? saved : (filled(atStart) ? atStart.trim() : null);
    }

    // ------------------------------------------------------------------ Fast2SMS

    public String fast2smsKey() {
        return either(F2S_KEY, props.getSms().getFast2smsKey());
    }

    public String fast2smsOtpId() {
        return either(F2S_OTP_ID, props.getSms().getFast2smsOtpId());
    }

    public String fast2smsSender() {
        return saved(F2S_SENDER);
    }

    public String fast2smsMessageId() {
        return saved(F2S_MESSAGE);
    }

    /** The chosen route; with none chosen, the OTP API when a template id is there and Quick SMS otherwise. */
    public Route fast2smsRoute() {
        String saved = saved(F2S_ROUTE);
        if (saved != null) {
            try {
                return Route.valueOf(saved.toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException e) {
                // an unknown word in the table: fall through to the default
            }
        }
        return filled(fast2smsOtpId()) ? Route.OTP : Route.QUICK;
    }

    /** True when Fast2SMS has all it needs for the chosen route. */
    public boolean fast2smsReady() {
        if (!filled(fast2smsKey())) {
            return false;
        }
        return switch (fast2smsRoute()) {
            case QUICK -> true;
            case OTP -> filled(fast2smsOtpId());
            case DLT -> filled(fast2smsSender()) && filled(fast2smsMessageId());
        };
    }

    public boolean twilioReady() {
        AppProperties.Sms sms = props.getSms();
        return filled(sms.getTwilioSid()) && filled(sms.getTwilioToken()) && filled(sms.getTwilioFrom());
    }

    public boolean smsReady() {
        return fast2smsReady() || twilioReady();
    }

    // -------------------------------------------------------------------- Google

    public String googleClientId() {
        return either(GOOGLE_ID, props.getGoogle().getClientId());
    }

    public String googleClientSecret() {
        return either(GOOGLE_SECRET, props.getGoogle().getClientSecret());
    }

    public boolean googleReady() {
        return filled(googleClientId()) && filled(googleClientSecret());
    }

    // ------------------------------------------------------------ the code itself

    /** The demo code can be locked off for good by starting the app with APP_DEMO_OTP_ON_SCREEN=false. */
    public boolean demoAllowed() {
        return props.getDemo().isOtpOnScreen();
    }

    /** What the console chose, or null when it has chosen nothing. */
    public OtpService.Mode chosenMode() {
        String saved = saved(MODE);
        if (saved == null) {
            return null;
        }
        try {
            return OtpService.Mode.valueOf(saved.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /**
     * How a code is delivered now. Real SMS needs a service that is ready, and the demo code needs to be allowed;
     * a choice that cannot be carried out falls back to the next safe one, never to the demo code by surprise.
     */
    @Override
    public OtpService.Mode mode() {
        OtpService.Mode chosen = chosenMode();
        if (chosen == OtpService.Mode.OFF) {
            return OtpService.Mode.OFF;
        }
        if (chosen == OtpService.Mode.SMS) {
            return smsReady() ? OtpService.Mode.SMS : OtpService.Mode.OFF;
        }
        if (chosen == OtpService.Mode.DEMO) {
            return demoAllowed() ? OtpService.Mode.DEMO : (smsReady() ? OtpService.Mode.SMS : OtpService.Mode.OFF);
        }
        return smsReady() ? OtpService.Mode.SMS : (demoAllowed() ? OtpService.Mode.DEMO : OtpService.Mode.OFF);
    }

    /**
     * True when a mobile number or Google account that is new here may register and be let in at once, without
     * waiting for the office. Meant for a demo: a real institution checks each registration first.
     */
    @Override
    public boolean openJoin() {
        String saved = saved(OPEN);
        return saved == null ? props.getDemo().isOpenJoin() : "true".equalsIgnoreCase(saved);
    }
}
