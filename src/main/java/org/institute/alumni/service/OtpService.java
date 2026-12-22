package org.institute.alumni.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.institute.alumni.config.AppProperties;
import org.institute.alumni.domain.Role;
import org.institute.alumni.domain.UserAccount;
import org.institute.alumni.repository.UserAccountRepository;
import org.springframework.stereotype.Service;

/**
 * Signing in with a code sent to the member's mobile number, in place of a password.
 *
 * A code is six digits, works for five minutes and for five tries, and only its hash is kept. A number gets
 * a new code no sooner than 30 seconds after the last and at most five an hour, and only a number that is on
 * a member's account is ever sent one. Admin and platform logins have no part in this.
 *
 * With an SMS service connected the code goes to the phone and is never shown. With none connected and the
 * demo setting on, the code is shown on the screen so the demo can be tried; that is not safe for a real
 * site, where anyone who knew a member's number could then sign in as them, so the setting is one of the
 * demo sign-in settings that must be switched off before real use.
 */
@Service
public class OtpService {

    public static final Duration LIFE = Duration.ofMinutes(5);
    static final int TRIES = 5;
    static final Duration GAP = Duration.ofSeconds(30);
    static final int SENDS_AN_HOUR = 5;

    /** What happened when a code was asked for. */
    public enum Sent {
        /** Sent to the phone by SMS. */
        SMS,
        /** No SMS service: shown on the screen (demo only). */
        ON_SCREEN,
        /** The number is not on any member's account. */
        UNKNOWN,
        /** Asked again too quickly. */
        TOO_SOON,
        /** Too many codes for this number in the last hour. */
        TOO_MANY,
        /** The SMS service refused or could not be reached. */
        FAILED,
        /** No SMS service and the demo setting is off: there is no way to deliver a code. */
        OFF
    }

    /** The outcome of asking for a code. The code itself is present only when it is to be shown on screen. */
    public record Asked(Sent how, String code) {
    }

    /** What happened when a code was typed in. */
    public enum Check { RIGHT, WRONG, SPENT }

    /** The outcome of checking a code: the account when it was right, and how many tries are left when wrong. */
    public record Checked(Check result, UserAccount account, int triesLeft) {
    }

    private static final class Entry {
        byte[] salt;
        byte[] hash;
        Instant expires = Instant.EPOCH;
        int triesLeft;
        final Deque<Instant> sends = new ArrayDeque<>();
    }

    private final UserAccountRepository accounts;
    private final CodeSender sender;
    private final AppProperties props;
    private final SecureRandom random = new SecureRandom();
    private final Map<String, Entry> entries = new ConcurrentHashMap<>();

    public OtpService(UserAccountRepository accounts, CodeSender sender, AppProperties props) {
        this.accounts = accounts;
        this.sender = sender;
        this.props = props;
    }

    /** True when a code can reach the member at all: by SMS, or on the screen in the demo. */
    public boolean isAvailable() {
        return sender.isOn() || isOnScreen();
    }

    /** True when codes are shown on the screen because no SMS service is connected (demo only). */
    public boolean isOnScreen() {
        return !sender.isOn() && props.getDemo().isOtpOnScreen();
    }

    private Optional<UserAccount> member(String mobile) {
        return mobile == null ? Optional.empty()
                : accounts.findByMobile(mobile).filter(a -> a.getRole() == Role.ALUMNUS);
    }

    /** Makes a new code for the number and delivers it. */
    public Asked ask(String mobile) {
        if (!isAvailable()) {
            return new Asked(Sent.OFF, null);
        }
        if (member(mobile).isEmpty()) {
            return new Asked(Sent.UNKNOWN, null);
        }
        Instant now = Instant.now();
        Entry entry = entries.computeIfAbsent(mobile, m -> new Entry());
        String code;
        synchronized (entry) {
            while (!entry.sends.isEmpty() && entry.sends.peekFirst().isBefore(now.minus(Duration.ofHours(1)))) {
                entry.sends.removeFirst();
            }
            if (!entry.sends.isEmpty() && entry.sends.peekLast().isAfter(now.minus(GAP))) {
                return new Asked(Sent.TOO_SOON, null);
            }
            if (entry.sends.size() >= SENDS_AN_HOUR) {
                return new Asked(Sent.TOO_MANY, null);
            }
            code = String.format("%06d", random.nextInt(1_000_000));
            entry.salt = new byte[16];
            random.nextBytes(entry.salt);
            entry.hash = hash(entry.salt, code);
            entry.expires = now.plus(LIFE);
            entry.triesLeft = TRIES;
            entry.sends.addLast(now);
        }
        if (sender.isOn()) {
            return new Asked(sender.sendCode(mobile, code) ? Sent.SMS : Sent.FAILED, null);
        }
        return new Asked(Sent.ON_SCREEN, code);
    }

    /** Checks what was typed against the code last made for the number. A right code is used up. */
    public Checked check(String mobile, String typed) {
        Entry entry = mobile == null ? null : entries.get(mobile);
        if (entry == null) {
            return new Checked(Check.SPENT, null, 0);
        }
        synchronized (entry) {
            if (entry.hash == null || entry.triesLeft <= 0 || Instant.now().isAfter(entry.expires)) {
                entry.hash = null;
                return new Checked(Check.SPENT, null, 0);
            }
            String digits = typed == null ? "" : typed.replaceAll("[^0-9]", "");
            if (!MessageDigest.isEqual(entry.hash, hash(entry.salt, digits))) {
                entry.triesLeft--;
                if (entry.triesLeft <= 0) {
                    entry.hash = null;
                    return new Checked(Check.SPENT, null, 0);
                }
                return new Checked(Check.WRONG, null, entry.triesLeft);
            }
            entry.hash = null;
        }
        return member(mobile).map(account -> new Checked(Check.RIGHT, account, 0))
                .orElseGet(() -> new Checked(Check.SPENT, null, 0));
    }

    private static byte[] hash(byte[] salt, String code) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            digest.update(salt);
            return digest.digest(code.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
