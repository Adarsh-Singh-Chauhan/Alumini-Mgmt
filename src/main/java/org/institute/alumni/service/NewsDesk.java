package org.institute.alumni.service;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.institute.alumni.config.PhotoLibrary;
import org.institute.alumni.domain.Reunion;
import org.institute.alumni.domain.ToolEntry;
import org.institute.alumni.repository.AlumnusRepository;
import org.institute.alumni.repository.JobRepository;
import org.institute.alumni.repository.MentorProfileRepository;
import org.institute.alumni.repository.ReunionRepository;
import org.institute.alumni.repository.ToolEntryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The news on the home page: the latest stories the offices have passed, and a few figures read from the
 * database as it stands now. The page asks for it again every minute, so a story shows up without a reload.
 * Everything here comes from this site's own records; nothing is fetched from outside.
 */
@Service
public class NewsDesk {

    /** The site's readers are in India, so "today" is India's today wherever the server runs. */
    private static final ZoneId INDIA = ZoneId.of("Asia/Kolkata");
    private static final DateTimeFormatter TODAY = DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.ENGLISH);
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH);
    private static final int MOST = 12;
    /** Many open pages ask at once; one reading of the database serves them all for this long. */
    private static final Duration KEEP = Duration.ofSeconds(15);

    public record Story(long id, String title, String body, String place, String tag, String by, String ago,
            String flag, String img, String alt, int width, int height) { }

    public record Fact(String key, String value, String label, String href) { }

    public record Feed(String today, List<Story> stories, List<Fact> facts) { }

    private final ToolEntryRepository entries;
    private final ReunionRepository reunions;
    private final JobRepository jobs;
    private final AlumnusRepository alumni;
    private final MentorProfileRepository mentors;
    private final PhotoLibrary photos;

    private volatile Feed kept;
    private volatile long keptAt;

    public NewsDesk(ToolEntryRepository entries, ReunionRepository reunions, JobRepository jobs,
            AlumnusRepository alumni, MentorProfileRepository mentors, PhotoLibrary photos) {
        this.entries = entries;
        this.reunions = reunions;
        this.jobs = jobs;
        this.alumni = alumni;
        this.mentors = mentors;
        this.photos = photos;
    }

    @Transactional(readOnly = true)
    public Feed feed() {
        Feed feed = kept;
        long now = System.nanoTime();
        if (feed == null || now - keptAt > KEEP.toNanos()) {
            feed = read();
            kept = feed;
            keptAt = now;
        }
        return feed;
    }

    /** Drops the kept reading, so the next reader gets the news as it stands. */
    public void forget() {
        kept = null;
    }

    private Feed read() {
        LocalDateTime now = LocalDateTime.now();
        LocalDate today = LocalDate.now(INDIA);
        List<ToolEntry> latest = entries.findByToolAndApprovedTrueOrderByCreatedAtDescIdDesc("milestones").stream()
                .limit(MOST).toList();
        // One story is put first each day. It moves down the list by one every day, so the page opens differently each morning.
        int pick = latest.isEmpty() ? -1 : Math.floorMod(today.toEpochDay(), latest.size());
        List<Story> stories = new ArrayList<>();
        int newThisWeek = 0;
        for (int i = 0; i < latest.size(); i++) {
            ToolEntry e = latest.get(i);
            // A story posted from the site has no photograph of its own: it gets one of its city, or a general one.
            PhotoLibrary.Photo photo = photos.get(e.getPhoto() != null ? e.getPhoto() : photos.forCity(e.getPlace()));
            long hours = Math.max(0, Duration.between(e.getCreatedAt(), now).toHours());
            if (hours < 24 * 7) {
                newThisWeek++;
            }
            String flag = i == pick ? "Story of the day" : (hours < 48 ? "New" : "");
            stories.add(new Story(e.getId(), e.getTitle(), e.getBody(), e.getPlace() == null ? "India" : e.getPlace(),
                    e.getTag() == null ? "News" : e.getTag(), e.getAuthorName() == null ? "Alumni office" : e.getAuthorName(),
                    ago(e.getCreatedAt(), now), flag, photo.getSmall(), photo.getAlt(), photo.getWidth(), photo.getHeight()));
        }
        return new Feed(TODAY.format(today), List.copyOf(stories), List.copyOf(facts(today, now, newThisWeek)));
    }

    private List<Fact> facts(LocalDate today, LocalDateTime now, int newThisWeek) {
        List<Fact> facts = new ArrayList<>();
        List<Reunion> coming = reunions.findByStartDateGreaterThanEqualOrderByStartDateAsc(today);
        if (!coming.isEmpty()) {
            Reunion next = coming.get(0);
            long days = ChronoUnit.DAYS.between(today, next.getStartDate());
            String when = days == 0 ? "Today" : (days == 1 ? "Tomorrow" : "In " + days + " days");
            facts.add(new Fact("reunion", when, next.getTitle(), "/reunions/" + next.getSlug()));
        }
        long open = jobs.count();
        if (open > 0) {
            facts.add(new Fact("jobs", String.valueOf(open), open == 1 ? "job open" : "jobs and referrals open", "/jobs"));
        }
        long joined = alumni.countByApprovedTrueAndCreatedAtAfter(now.minusDays(30));
        if (joined > 0) {
            facts.add(new Fact("joined", String.valueOf(joined), joined == 1 ? "alumnus joined this month" : "alumni joined this month", "/directory"));
        }
        long guides = mentors.count();
        if (guides > 0) {
            facts.add(new Fact("mentors", String.valueOf(guides), guides == 1 ? "mentor taking questions" : "mentors taking questions", "/mentors"));
        }
        if (newThisWeek > 0) {
            facts.add(new Fact("stories", String.valueOf(newThisWeek), newThisWeek == 1 ? "new story this week" : "new stories this week", "/tools/milestones"));
        }
        return facts;
    }

    /** How long ago, in the words a reader would use. Older than five weeks, the date itself. */
    static String ago(LocalDateTime then, LocalDateTime now) {
        long minutes = Math.max(0, Duration.between(then, now).toMinutes());
        if (minutes < 2) {
            return "Just now";
        }
        if (minutes < 60) {
            return minutes + " minutes ago";
        }
        long hours = minutes / 60;
        if (hours < 24) {
            return hours == 1 ? "1 hour ago" : hours + " hours ago";
        }
        long days = hours / 24;
        if (days == 1) {
            return "Yesterday";
        }
        if (days < 7) {
            return days + " days ago";
        }
        if (days < 35) {
            long weeks = days / 7;
            return weeks == 1 ? "1 week ago" : weeks + " weeks ago";
        }
        return DAY.format(then);
    }
}
