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
import org.institute.alumni.config.AppProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Sends the sign-in code by SMS through whichever service has been given its keys:
 * Fast2SMS (Indian numbers) or Twilio (any country). With no keys it is off, and the site falls back
 * to what {@link OtpService} decides. The code and the full number are never written to the log.
 */
@Component
public class SmsSender implements CodeSender {

    private static final Logger log = LoggerFactory.getLogger(SmsSender.class);

    private final AppProperties props;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();

    public SmsSender(AppProperties props) {
        this.props = props;
    }

    private static boolean filled(String s) {
        return s != null && !s.isBlank();
    }

    private boolean fast2sms() {
        AppProperties.Sms sms = props.getSms();
        return filled(sms.getFast2smsKey()) && filled(sms.getFast2smsOtpId());
    }

    private boolean twilio() {
        AppProperties.Sms sms = props.getSms();
        return filled(sms.getTwilioSid()) && filled(sms.getTwilioToken()) && filled(sms.getTwilioFrom());
    }

    @Override
    public boolean isOn() {
        return fast2sms() || twilio();
    }

    @Override
    public boolean sendCode(String mobile, String code) {
        try {
            boolean indian = mobile.startsWith("+91") && mobile.length() == 13;
            if (fast2sms() && indian) {
                return viaFast2sms(mobile.substring(3), code);
            }
            if (twilio()) {
                return viaTwilio(mobile, code);
            }
            return false;
        } catch (IOException e) {
            log.warn("The sign-in code could not be sent: {}", e.getClass().getSimpleName());
            return false;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    /** Fast2SMS "Send OTP": our own code goes out in the template the account owner registered there. */
    private boolean viaFast2sms(String tenDigits, String code) throws IOException, InterruptedException {
        AppProperties.Sms sms = props.getSms();
        String body = "{\"mobile\":\"" + tenDigits + "\",\"otp_id\":\"" + json(sms.getFast2smsOtpId().trim())
                + "\",\"otp\":\"" + code + "\",\"otp_expiry\":" + OtpService.LIFE.toMinutes() + "}";
        HttpRequest request = HttpRequest.newBuilder(URI.create("https://www.fast2sms.com/dev/otp/send"))
                .timeout(Duration.ofSeconds(12))
                .header("Authorization", sms.getFast2smsKey().trim())
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
        boolean ok = response.statusCode() == 200 && response.body().replace(" ", "").contains("\"return\":true");
        if (!ok) {
            log.warn("Fast2SMS did not take the sign-in code (HTTP {})", response.statusCode());
        }
        return ok;
    }

    /** Twilio's message resource: a plain text message from the account's own number. */
    private boolean viaTwilio(String mobile, String code) throws IOException, InterruptedException {
        AppProperties.Sms sms = props.getSms();
        String text = "Your " + props.getInstitute().getShortName() + " alumni sign-in code is " + code
                + ". It works for " + OtpService.LIFE.toMinutes() + " minutes. Do not share it.";
        String form = "To=" + enc(mobile) + "&From=" + enc(sms.getTwilioFrom().trim()) + "&Body=" + enc(text);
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
        }
        return ok;
    }

    private static String enc(String s) {
        return URLEncoder.encode(s, StandardCharsets.UTF_8);
    }

    private static String json(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
