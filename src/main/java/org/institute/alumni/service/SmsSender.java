package org.institute.alumni.service;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.institute.alumni.config.AppProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Sends the sign-in code by SMS through whichever service has its keys: Fast2SMS (Indian numbers), set from the
 * platform console or at start, or Twilio (any country), set at start. With no keys it is off.
 * The code, the full number and the keys are never written to the log.
 *
 * Fast2SMS, as its documentation describes it (docs.fast2sms.com, read December 2026):
 * Quick SMS is GET /dev/bulkV2 with route=q; a DLT template is POST /dev/bulkV2 with route=dlt; the OTP API is
 * POST /dev/otp/send with the id of an OTP template; the wallet is POST /dev/wallet. The key goes in the
 * Authorization header, and a number is ten digits without +91.
 */
@Component
public class SmsSender implements CodeSender {

    /** What the service answered, in words fit to show the platform team. */
    public record Reply(boolean ok, String note) {
    }

    private static final Logger log = LoggerFactory.getLogger(SmsSender.class);
    private static final String FAST2SMS = "https://www.fast2sms.com/dev";
    private static final Pattern MESSAGE = Pattern.compile("\"message\"\\s*:\\s*\\[?\\s*\"([^\"]{0,200})");
    private static final Pattern WALLET = Pattern.compile("\"wallet\"\\s*:\\s*\"?([0-9]+(?:\\.[0-9]+)?)");

    private final AppProperties props;
    private final SignInSettings settings;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();

    public SmsSender(AppProperties props, SignInSettings settings) {
        this.props = props;
        this.settings = settings;
    }

    @Override
    public boolean isOn() {
        return settings.smsReady();
    }

    @Override
    public boolean sendCode(String mobile, String code) {
        return deliver(mobile, code).ok();
    }

    /** Sends the code and says how it went. */
    public Reply deliver(String mobile, String code) {
        try {
            boolean indian = mobile != null && mobile.startsWith("+91") && mobile.length() == 13;
            if (settings.fast2smsReady() && indian) {
                return viaFast2sms(mobile.substring(3), code);
            }
            if (settings.twilioReady()) {
                return viaTwilio(mobile, code);
            }
            return new Reply(false, settings.fast2smsReady()
                    ? "Fast2SMS sends to Indian numbers only: give a 10-digit number."
                    : "No SMS service is set up yet.");
        } catch (IOException e) {
            log.warn("The sign-in code could not be sent: {}", e.getClass().getSimpleName());
            return new Reply(false, "The SMS service could not be reached. Check the connection and try again.");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return new Reply(false, "Sending was interrupted. Try again.");
        }
    }

    /** Asks Fast2SMS for the wallet balance: a way to check the key without sending a message. */
    public Reply balance() {
        String key = settings.fast2smsKey();
        if (key == null) {
            return new Reply(false, "Save the Fast2SMS API key first.");
        }
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(FAST2SMS + "/wallet"))
                    .timeout(Duration.ofSeconds(12))
                    .header("Authorization", key)
                    .POST(HttpRequest.BodyPublishers.noBody())
                    .build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            Matcher wallet = WALLET.matcher(response.body());
            if (response.statusCode() == 200 && accepted(response.body()) && wallet.find()) {
                return new Reply(true, "The key works. Wallet balance: \u20B9" + wallet.group(1) + ".");
            }
            return new Reply(false, "Fast2SMS did not accept the key" + said(response) + ".");
        } catch (IOException e) {
            log.warn("Fast2SMS could not be reached: {}", e.getClass().getSimpleName());
            return new Reply(false, "Fast2SMS could not be reached. Check the connection and try again.");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return new Reply(false, "The check was interrupted. Try again.");
        }
    }

    private String text(String code) {
        return "Your " + props.getInstitute().getShortName() + " alumni sign-in code is " + code
                + ". It works for " + OtpService.LIFE.toMinutes() + " minutes. Do not share it.";
    }

    private Reply viaFast2sms(String tenDigits, String code) throws IOException, InterruptedException {
        String key = settings.fast2smsKey();
        HttpRequest.Builder request;
        switch (settings.fast2smsRoute()) {
            case OTP:
                // The OTP API: our own code goes out in the template the account owner made there.
                request = HttpRequest.newBuilder(URI.create(FAST2SMS + "/otp/send"))
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString("{\"mobile\":\"" + tenDigits + "\",\"otp_id\":\""
                                + json(settings.fast2smsOtpId()) + "\",\"otp\":\"" + code + "\",\"otp_expiry\":"
                                + OtpService.LIFE.toMinutes() + "}"));
                break;
            case DLT:
                // A DLT template with one variable: the code.
                request = HttpRequest.newBuilder(URI.create(FAST2SMS + "/bulkV2"))
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString("{\"route\":\"dlt\",\"sender_id\":\""
                                + json(settings.fast2smsSender()) + "\",\"message\":\"" + json(settings.fast2smsMessageId())
                                + "\",\"variables_values\":\"" + code + "\",\"numbers\":\"" + tenDigits + "\"}"));
                break;
            case QUICK:
            default:
                request = HttpRequest.newBuilder(URI.create(FAST2SMS + "/bulkV2?route=q&message=" + enc(text(code))
                        + "&numbers=" + tenDigits)).GET();
                break;
        }
        HttpResponse<String> response = http.send(request.timeout(Duration.ofSeconds(12)).header("Authorization", key).build(),
                HttpResponse.BodyHandlers.ofString());
        boolean ok = response.statusCode() == 200 && accepted(response.body());
        if (!ok) {
            log.warn("Fast2SMS did not take the sign-in code (HTTP {})", response.statusCode());
            return new Reply(false, "Fast2SMS did not send the message" + said(response) + ".");
        }
        return new Reply(true, "Fast2SMS took the message. It should reach the phone in a few seconds.");
    }

    /** Twilio's message resource: a plain text message from the account's own number. */
    private Reply viaTwilio(String mobile, String code) throws IOException, InterruptedException {
        AppProperties.Sms sms = props.getSms();
        String form = "To=" + enc(mobile) + "&From=" + enc(sms.getTwilioFrom().trim()) + "&Body=" + enc(text(code));
        String basic = Base64.getEncoder().encodeToString(
                (sms.getTwilioSid().trim() + ":" + sms.getTwilioToken().trim()).getBytes(StandardCharsets.UTF_8));
        HttpRequest request = HttpRequest.newBuilder(URI.create(
                        "https://api.twilio.com/2010-04-01/Accounts/" + enc(sms.getTwilioSid().trim()) + "/Messages.json"))
                .timeout(Duration.ofSeconds(12))
                .header("Authorization", "Basic " + basic)
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(form))
                .build();
        HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
        boolean ok = response.statusCode() >= 200 && response.statusCode() < 300;
        if (!ok) {
            log.warn("Twilio did not take the sign-in code (HTTP {})", response.statusCode());
            return new Reply(false, "Twilio did not send the message (HTTP " + response.statusCode() + ").");
        }
        return new Reply(true, "Twilio took the message.");
    }

    /** Fast2SMS answers "return": true, or "true" in quotes from the wallet. */
    private static boolean accepted(String body) {
        String tight = body == null ? "" : body.replace(" ", "");
        return tight.contains("\"return\":true") || tight.contains("\"return\":\"true\"");
    }

    /** The service's own words about a refusal, kept short and plain, for the platform team to read. */
    private static String said(HttpResponse<String> response) {
        Matcher message = MESSAGE.matcher(response.body() == null ? "" : response.body());
        String words = message.find() ? message.group(1).replaceAll("[^\\p{L}\\p{N} .,:;()'/&-]", " ").trim() : "";
        return words.isEmpty() ? " (HTTP " + response.statusCode() + ")" : ": \u201C" + words + "\u201D";
    }

    private static String enc(String s) {
        return URLEncoder.encode(s, StandardCharsets.UTF_8);
    }

    private static String json(String s) {
        return s == null ? "" : s.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
