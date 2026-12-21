package org.institute.alumni.config;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAccessor;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.institute.alumni.domain.ChapterMeet;
import org.springframework.stereotype.Component;

/** Read by the templates as {@code @fmt}: Indian digit grouping, rupees, dates. */
@Component("fmt")
public class Formats {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter SHORT_DAY = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH);
    private static final DateTimeFormatter MEET = DateTimeFormatter.ofPattern("EEEE d MMMM yyyy, h:mm a", Locale.ENGLISH);
    private static final DateTimeFormatter ZONE = DateTimeFormatter.ofPattern("zzz", Locale.ENGLISH);

    /** 4130000 becomes 41,30,000: the last three digits, then pairs. */
    public String group(long n) {
        String digits = Long.toString(Math.abs(n));
        if (digits.length() <= 3) {
            return (n < 0 ? "-" : "") + digits;
        }
        String tail = digits.substring(digits.length() - 3);
        String head = digits.substring(0, digits.length() - 3);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < head.length(); i++) {
            if (i > 0 && (head.length() - i) % 2 == 0) {
                sb.append(',');
            }
            sb.append(head.charAt(i));
        }
        return (n < 0 ? "-" : "") + sb + "," + tail;
    }

    public String inr(long rupees) {
        return "\u20B9" + group(rupees);
    }

    /** Large sums the way they are spoken: 3.3 crore, 45 lakh. */
    public String crore(long rupees) {
        if (rupees >= 1_00_00_000L) {
            return "\u20B9" + trim(rupees / 1e7) + " crore";
        }
        if (rupees >= 1_00_000L) {
            return "\u20B9" + trim(rupees / 1e5) + " lakh";
        }
        return inr(rupees);
    }

    private String trim(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
    }

    public int pct(long part, long whole) {
        return whole <= 0 ? 0 : (int) Math.max(0, Math.min(100, Math.round(part * 100.0 / whole)));
    }

    public String day(LocalDate date) {
        return date == null ? "" : DAY.format(date);
    }

    public String shortDay(TemporalAccessor date) {
        return date == null ? "" : SHORT_DAY.format(date);
    }

    /** "Old campus" reads as "old campus" inside a sentence; "Mumbai" and "New Delhi" stay as they are. */
    public String midSentence(String place) {
        if (place == null || place.length() < 2) {
            return place;
        }
        int space = place.indexOf(' ');
        boolean properNoun = space < 0 || (space + 1 < place.length() && Character.isUpperCase(place.charAt(space + 1)));
        return properNoun ? place : Character.toLowerCase(place.charAt(0)) + place.substring(1);
    }

    public ZonedDateTime zoned(ChapterMeet meet) {
        return meet.getStartsAt().atZone(ZoneId.of(meet.getChapter().getTimeZone()));
    }

    /** "10 Jan, Koramangala", as in the chapters table. */
    public String meetLine(ChapterMeet meet) {
        return meet == null ? "To be announced" : shortDay(meet.getStartsAt()) + ", " + meet.getVenue();
    }

    public String meetLocal(ChapterMeet meet) {
        ZonedDateTime z = zoned(meet);
        return MEET.format(z).replace("AM", "am").replace("PM", "pm") + " " + ZONE.format(z);
    }

    public String meetIso(ChapterMeet meet) {
        return zoned(meet).toOffsetDateTime().toString();
    }

    /** Magazine contents are stored one item a line, as "Title | standfirst". */
    public List<String[]> items(String contents) {
        List<String[]> items = new ArrayList<>();
        if (contents == null) {
            return items;
        }
        for (String line : contents.split("\\R")) {
            if (line.isBlank()) {
                continue;
            }
            String[] parts = line.split("\\|", 2);
            items.add(new String[] {parts[0].trim(), parts.length > 1 ? parts[1].trim() : ""});
        }
        return items;
    }

    public List<String> lines(String text) {
        return text == null ? List.of() : text.lines().map(line -> line.trim()).filter(s -> !s.isEmpty()).toList();
    }
}
