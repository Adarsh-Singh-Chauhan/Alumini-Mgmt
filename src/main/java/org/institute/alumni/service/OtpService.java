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
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * Signing in with a code sent to a mobile number, in place of a password.
 *
 * With an SMS service connected ({@link Mode#SMS}) a code is six random digits, works for five minutes and
 * for five tries, and only its hash is kept. A number gets a new code no sooner than 30 seconds after the last
 * and at most five an hour; one address on the network can ask for only so many; and the code is never shown.
 *
 * In the demo ({@link Mode#DEMO}) nothing is sent: the code is the same for every number and the page says what
 * it is. That lets anyone try the site, and it also means anyone who knows a member's number can sign in as
 * them, so it is for a demo only. Real SMS, or switching the code off, ends it.
 *
 * Where joining is open, a number that is on no account is given a code too, and a right code lets its owner
 * fill in the registration form. A number on an office or platform login never signs in by code.
 */
@Service
public class OtpService {

    public static final Duration LIFE = Duration.ofMinutes(5);
    /** The one code of the demo. */
    public static final String DEMO_CODE = "123456";
    static final int TRIES = 5;
    static final Duration GAP = Duration.ofSeconds(30);
    static final int SENDS_AN_HOUR = 5;
    /** Real messages one network address may ask for in ten minutes, whatever numbers it names. */
    static final int SENDS_PER_ADDRESS = 8;
    /** Real messages to numbers that are on no account, across the whole site, in an hour. */
    static final int NEW_NUMBERS_AN_HOUR = 60;
    /** Numbers remembered at once. Past this the oldest spent ones are dropped. */
    static final int REMEMBERED = 5000;

    /** How a code reaches its number. */
    public enum Mode { DEMO, SMS, OFF }

    /** What decides the mode and whether new numbers may join. */
    public interface Policy {
        Mode mode();

        boolean openJoin();
    }

    /** What happened when a code was asked for. */
    public enum Sent {
        /** Sent to the phone by SMS. */
        SMS,
        /** Demo: nothing was sent; the code is the demo code and the page says so. */
        ON_SCREEN,
        /** The number is not one that can sign in or join here. */
        UNKNOWN,
        /** Asked again too quickly. */
        TOO_SOON,
        /** Too many codes for this number, or from this address, in the last while. */
        TOO_MANY,
        /** The SMS service refused or could not be reached. */
        FAILED,
        /** Signing in with a code is switched off. */
        OFF
    }

    /** The outcome of asking for a code. The code itself is present only in the demo. */
    public record Asked(Sent how, String code, boolean newHere) {
        public Asked(Sent how, String code) {
            this(how, code, false);
        }
    }

    /** What happened when a code was typed in. */
    public enum Check {
        /** Right, and the number is a member's: sign them in. */
        RIGHT,
        /** Right, and the number is on no account: its owner may register with it. */
        NEW,
        WRONG,
        SPENT
    }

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
    private final Policy policy;
    private final SecureRandom random = new SecureRandom();
    private final Map<String, Entry> entries = new ConcurrentHashMap<>();
    private final Map<String, Deque<Instant>> byAddress = new ConcurrentHashMap<>();
    private final Deque<Instant> toNewNumbers = new ArrayDeque<>();

    @Autowired
    public OtpService(UserAccountRepository accounts, CodeSender sender, Policy policy) {
        this.accounts = accounts;
        this.sender = sender;
        this.policy = policy;
    }

    /** With no console behind it: real SMS when the sender is on, else the demo code if the app allows it. */
    public OtpService(UserAccountRepository accounts, CodeSender sender, AppProperties props) {
        this(accounts, sender, new Policy() {
            @Override public Mode mode() {
                return sender.isOn() ? Mode.SMS : (props.getDemo().isOtpOnScreen() ? Mode.DEMO : Mode.OFF);
            }

            @Override public boolean openJoin() {
                return props.getDemo().isOpenJoin();
            }
        });
    }

    /** True when signing in with a code is on at all. */
    public boolean isAvailable() {
        return policy.mode() != Mode.OFF;
    }

    /** True in the demo, where nothing is sent and the page says what the code is. */
    public boolean isOnScreen() {
        return policy.mode() == Mode.DEMO;
    }

    /** True when a number that is new here may register after its code. */
    public boolean isOpenToNewNumbers() {
        return isAvailable() && policy.openJoin();
    }

    private Optional<UserAccount> member(String mobile) {
        return mobile == null ? Optional.empty()
                : accounts.findByMobile(mobile).filter(a -> a.getRole() == Role.ALUMNUS);
    }

    public Asked ask(String mobile) {
        return ask(mobile, null);
    }

    /** Makes a new code for the number and delivers it. The address is that of whoever asked, when it is known. */
    public Asked ask(String mobile, String address) {
        Mode mode = policy.mode();
        if (mode == Mode.OFF) {
            return new Asked(Sent.OFF, null);
        }
        if (mobile == null) {
            return new Asked(Sent.UNKNOWN, null);
        }
        Optional<UserAccount> holder = accounts.findByMobile(mobile);
        boolean isMember = holder.filter(a -> a.getRole() == Role.ALUMNUS).isPresent();
        // A number on an office or platform login never signs in by code; a new number only where joining is open.
        if (!isMember && (holder.isPresent() || !policy.openJoin())) {
            return new Asked(Sent.UNKNOWN, null);
        }
        boolean newHere = !isMember;
        Instant now = Instant.now();
        if (entries.size() > REMEMBERED) {
            entries.values().removeIf(old -> old.expires.isBefore(now.minus(Duration.ofHours(1))));
            if (entries.size() > REMEMBERED * 4) {
                return new Asked(Sent.TOO_MANY, null);
            }
        }
        if (mode == Mode.SMS && !mayAsk(address, newHere, now)) {
            return new Asked(Sent.TOO_MANY, null);
        }
        Entry entry = entries.computeIfAbsent(mobile, m -> new Entry());
        String code;
        synchronized (entry) {
            if (mode == Mode.SMS) {
                while (!entry.sends.isEmpty() && entry.sends.peekFirst().isBefore(now.minus(Duration.ofHours(1)))) {
                    entry.sends.removeFirst();
                }
                if (!entry.sends.isEmpty() && entry.sends.peekLast().isAfter(now.minus(GAP))) {
                    return new Asked(Sent.TOO_SOON, null);
                }
                if (entry.sends.size() >= SENDS_AN_HOUR) {
                    return new Asked(Sent.TOO_MANY, null);
                }
                entry.sends.addLast(now);
            }
            code = mode == Mode.DEMO ? DEMO_CODE : String.format("%06d", random.nextInt(1_000_000));
            entry.salt = new byte[16];
            random.nextBytes(entry.salt);
            entry.hash = hash(entry.salt, code);
            entry.expires = now.plus(LIFE);
            entry.triesLeft = TRIES;
        }
        if (mode == Mode.SMS) {
            return new Asked(sender.sendCode(mobile, code) ? Sent.SMS : Sent.FAILED, null, newHere);
        }
        return new Asked(Sent.ON_SCREEN, code, newHere);
    }

    /**
     * Real messages cost money and reach real phones, so they are rationed twice over: by the address that asks,
     * and, for numbers that are on no account, across the whole site. Without this an open site could be made
     * to send messages to any number at all.
     */
    private boolean mayAsk(String address, boolean newHere, Instant now) {
        if (address != null) {
            if (byAddress.size() > REMEMBERED) {
                byAddress.values().removeIf(times -> {
                    synchronized (times) {
                        return times.isEmpty() || times.peekLast().isBefore(now.minus(Duration.ofMinutes(10)));
                    }
                });
            }
            Deque<Instant> times = byAddress.computeIfAbsent(address, a -> new ArrayDeque<>());
            synchronized (times) {
                while (!times.isEmpty() && times.peekFirst().isBefore(now.minus(Duration.ofMinutes(10)))) {
                    times.removeFirst();
                }
                if (times.size() >= SENDS_PER_ADDRESS) {
                    return false;
                }
                times.addLast(now);
            }
        }
        if (newHere) {
            synchronized (toNewNumbers) {
                while (!toNewNumbers.isEmpty() && toNewNumbers.peekFirst().isBefore(now.minus(Duration.ofHours(1)))) {
                    toNewNumbers.removeFirst();
                }
                if (toNewNumbers.size() >= NEW_NUMBERS_AN_HOUR) {
                    return false;
                }
                toNewNumbers.addLast(now);
            }
        }
        return true;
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
        Optional<UserAccount> holder = accounts.findByMobile(mobile);
        if (holder.isEmpty()) {
            return new Checked(policy.openJoin() ? Check.NEW : Check.SPENT, null, 0);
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
