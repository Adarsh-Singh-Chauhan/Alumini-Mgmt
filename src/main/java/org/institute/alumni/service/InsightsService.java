package org.institute.alumni.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import org.institute.alumni.config.Formats;
import org.institute.alumni.config.ToolShelf;
import org.institute.alumni.domain.Fund;
import org.institute.alumni.domain.Institution;
import org.institute.alumni.domain.Job;
import org.institute.alumni.domain.OfficeLogEntry;
import org.institute.alumni.domain.Pledge;
import org.institute.alumni.domain.Role;
import org.institute.alumni.domain.Rsvp;
import org.institute.alumni.repository.AlumnusRepository;
import org.institute.alumni.repository.FundRepository;
import org.institute.alumni.repository.InstitutionRepository;
import org.institute.alumni.repository.JobRepository;
import org.institute.alumni.repository.OfficeLogRepository;
import org.institute.alumni.repository.PledgeRepository;
import org.institute.alumni.repository.RsvpRepository;
import org.institute.alumni.repository.ToolEntryRepository;
import org.institute.alumni.repository.UserAccountRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The figures behind the reports pages. An institution's admin gets a report on their own institution; the
 * platform team gets one on every institution, or on the one they pick. The counting is done by the database.
 */
@Service
public class InsightsService {

    /** How many months the "members joining" line covers. */
    static final int MONTHS = 12;
    /** How many days the office activity columns cover. */
    static final int DAYS = 14;
    /** Lines beyond this many institutions are folded into one grey "other" line. */
    static final int LINES = 6;
    /** How many weeks the posts chart goes back. */
    static final int WEEKS = 8;

    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("MMM", Locale.ENGLISH);
    private static final DateTimeFormatter MONTH_YEAR = DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter MONTH_FULL = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH);

    /** One institution on the platform team's comparison table. */
    public static final class InstitutionRow {
        public final Long id;
        public final String name;
        public final String shortName;
        public final boolean active;
        public final long members;
        public final long waiting;
        public final long admins;
        public final long joined;
        public final int complete;

        InstitutionRow(Institution i, long members, long waiting, long admins, long joined, int complete) {
            this.id = i.getId();
            this.name = i.getName();
            this.shortName = i.getShortName();
            this.active = i.isActive();
            this.members = members;
            this.waiting = waiting;
            this.admins = admins;
            this.joined = joined;
            this.complete = complete;
        }
    }

    /** Everything one reports page shows. */
    public static final class Report {
        /** The institution's name, or "All institutions". */
        public String scope;
        /** True when the report covers every institution. */
        public boolean platform;
        public List<Charts.Stat> stats = new ArrayList<>();
        public Charts.LineChart joining;
        public Charts.ColumnChart byDecade;
        public Charts.ColumnChart activity;
        public List<Charts.Bar> byProgramme = List.of();
        public List<Charts.Bar> byCity = List.of();
        public List<Charts.Bar> byCountry = List.of();
        public List<Charts.Bar> byEmployer = List.of();
        public List<Charts.Bar> byTool = List.of();
        public List<Charts.Bar> byJobArea = List.of();
        public List<Charts.Bar> byInstitution = List.of();
        public List<Charts.Meter> completeness = List.of();
        /** The membership as one whole: split by institution for the platform team, by programme for one institution. */
        public Charts.Split split;
        public String splitTitle;
        public String splitNote;
        public List<Charts.Meter> logins = List.of();
        public Charts.ColumnChart posting;
        public List<Charts.Bar> byReunion = List.of();
        public List<Charts.Bar> byFund = List.of();
        public List<Charts.Meter> funds = List.of();
        public List<InstitutionRow> institutions = List.of();
        public long members;
        public long waiting;
    }

    private final AlumnusRepository alumni;
    private final InstitutionRepository institutions;
    private final UserAccountRepository accounts;
    private final FundRepository funds;
    private final PledgeRepository pledges;
    private final RsvpRepository rsvps;
    private final ToolEntryRepository toolEntries;
    private final JobRepository jobs;
    private final OfficeLogRepository officeLog;
    private final ToolShelf shelf;
    private final Formats fmt;

    public InsightsService(AlumnusRepository alumni, InstitutionRepository institutions, UserAccountRepository accounts,
                           FundRepository funds, PledgeRepository pledges, RsvpRepository rsvps, ToolEntryRepository toolEntries,
                           JobRepository jobs, OfficeLogRepository officeLog, ToolShelf shelf, Formats fmt) {
        this.alumni = alumni;
        this.institutions = institutions;
        this.accounts = accounts;
        this.funds = funds;
        this.pledges = pledges;
        this.rsvps = rsvps;
        this.toolEntries = toolEntries;
        this.jobs = jobs;
        this.officeLog = officeLog;
        this.shelf = shelf;
        this.fmt = fmt;
    }

    /** The report for one institution, or for all of them when {@code scope} is null. */
    @Transactional(readOnly = true)
    public Report report(Institution scope) {
        Report r = new Report();
        r.platform = scope == null;
        r.scope = scope == null ? "All institutions" : scope.getName();
        Long only = scope == null ? null : scope.getId();
        LocalDateTime now = LocalDateTime.now();

        // Records: how many, how many waiting, how complete
        long members = 0;
        long waiting = 0;
        long emails = 0;
        long employers = 0;
        long phones = 0;
        Map<Long, long[]> perInstitution = new LinkedHashMap<>();
        for (Object[] row : alumni.recordCounts()) {
            Long id = (Long) row[0];
            boolean approved = (Boolean) row[1];
            long n = ((Number) row[2]).longValue();
            long[] mine = perInstitution.computeIfAbsent(id, k -> new long[5]);
            if (approved) {
                mine[0] += n;
                mine[2] += ((Number) row[3]).longValue();
                mine[3] += ((Number) row[4]).longValue();
                mine[4] += ((Number) row[5]).longValue();
            } else {
                mine[1] += n;
            }
            if (only != null && !only.equals(id)) {
                continue;
            }
            if (approved) {
                members += n;
                emails += ((Number) row[3]).longValue();
                employers += ((Number) row[4]).longValue();
                phones += ((Number) row[5]).longValue();
            } else {
                waiting += n;
            }
        }
        r.members = members;
        r.waiting = waiting;
        r.completeness = List.of(
                meter("Email on record", emails, members),
                meter("Phone on record", phones, members),
                meter("Employer on record", employers, members));

        // Members joining: one count a month, and the last 30 days against the 30 before
        YearMonth thisMonth = YearMonth.from(now);
        YearMonth first = thisMonth.minusMonths(MONTHS - 1);
        Map<Long, long[]> monthly = new TreeMap<>(Comparator.nullsLast(Comparator.naturalOrder()));
        long[] all = new long[MONTHS];
        long recent = 0;
        long before = 0;
        Map<Long, Long> recentBy = new LinkedHashMap<>();
        for (Object[] row : alumni.joinedSince(first.atDay(1).atStartOfDay())) {
            Long id = (Long) row[0];
            LocalDateTime at = (LocalDateTime) row[1];
            if (at.isAfter(now.minusDays(30))) {
                recentBy.merge(id, 1L, Long::sum);
            }
            if (only != null && !only.equals(id)) {
                continue;
            }
            int slot = (int) (first.until(YearMonth.from(at), java.time.temporal.ChronoUnit.MONTHS));
            if (slot >= 0 && slot < MONTHS) {
                all[slot]++;
                monthly.computeIfAbsent(id, k -> new long[MONTHS])[slot]++;
            }
            if (at.isAfter(now.minusDays(30))) {
                recent++;
            } else if (at.isAfter(now.minusDays(60))) {
                before++;
            }
        }
        List<String> monthLabels = new ArrayList<>();
        List<String> monthFull = new ArrayList<>();
        for (int i = 0; i < MONTHS; i++) {
            YearMonth m = first.plusMonths(i);
            monthLabels.add(i == 0 || m.getMonthValue() == 1 ? m.format(MONTH_YEAR) : m.format(MONTH));
            monthFull.add(m.format(MONTH_FULL));
        }
        List<Institution> everyInstitution = institutions.findAllByOrderByNameAsc();
        // Colour follows the institution (by the order it was added), not how big it is: the same in every chart.
        List<Institution> byAge = new ArrayList<>(everyInstitution);
        byAge.sort(Comparator.comparing(Institution::getId));
        Map<Long, Integer> colourOf = new LinkedHashMap<>();
        for (Institution i : byAge) {
            colourOf.put(i.getId(), colourOf.size() < LINES ? colourOf.size() + 1 : 0);
        }
        List<Charts.Input> inputs = new ArrayList<>();
        if (r.platform && monthly.size() > 1) {
            long[] other = new long[MONTHS];
            boolean anyOther = false;
            for (Institution i : byAge) {
                long[] mine = monthly.get(i.getId());
                if (mine == null) {
                    continue;
                }
                int slot = colourOf.get(i.getId());
                if (slot > 0) {
                    inputs.add(new Charts.Input(i.getShortName(), slot, toList(mine)));
                } else {
                    anyOther = true;
                    for (int k = 0; k < MONTHS; k++) {
                        other[k] += mine[k];
                    }
                }
            }
            if (anyOther) {
                inputs.add(new Charts.Input("Other institutions", 0, toList(other)));
            }
        } else {
            inputs.add(new Charts.Input("Members who joined", 1, toList(all)));
        }
        r.joining = Charts.lines(monthLabels, monthFull, inputs, fmt::group);

        // Who the members are
        List<Object[]> programmeRows = merged(alumni.programmeCounts(), only);
        r.byProgramme = Charts.bars(programmeRows, 8, fmt::group);

        // The membership as one whole. The platform team sees it split by institution; one institution, by programme.
        List<Charts.Share> shares = new ArrayList<>();
        if (r.platform) {
            long rest = 0;
            for (Institution i : byAge) {
                long n = perInstitution.getOrDefault(i.getId(), new long[5])[0];
                if (colourOf.get(i.getId()) > 0) {
                    shares.add(new Charts.Share(i.getShortName(), n, colourOf.get(i.getId())));
                } else {
                    rest += n;
                }
            }
            shares.sort((a, b) -> Long.compare(b.value(), a.value()));
            shares.add(new Charts.Share("Other institutions", rest, 0));
            r.splitTitle = "Share of members by institution";
            r.splitNote = "How the approved members divide between the institutions";
        } else {
            // A programme keeps its colour by its place in the alphabet, whatever its size this month.
            List<String> names = new ArrayList<>();
            for (Object[] row : programmeRows) {
                names.add(String.valueOf(row[0]));
            }
            names.sort(String.CASE_INSENSITIVE_ORDER);
            long rest = 0;
            for (Object[] row : programmeRows) {
                int place = names.indexOf(String.valueOf(row[0]));
                long n = ((Number) row[1]).longValue();
                if (place < 5) {
                    shares.add(new Charts.Share(String.valueOf(row[0]), n, place + 1));
                } else {
                    rest += n;
                }
            }
            shares.add(new Charts.Share("Other programmes", rest, 0));
            r.splitTitle = "Share of members by programme";
            r.splitNote = "How the approved members divide between the programmes";
        }
        r.split = Charts.split(shares, fmt::group, "members");
        r.byCity = Charts.bars(merged(alumni.cityCounts(), only), 8, fmt::group);
        r.byCountry = Charts.bars(merged(alumni.countryCounts(), only), 8, fmt::group);
        r.byEmployer = Charts.bars(merged(alumni.companyCounts(), only), 8, fmt::group);
        Map<Integer, Long> decades = new TreeMap<>();
        for (Object[] row : alumni.batchYearCounts()) {
            if (only == null || only.equals(row[0])) {
                decades.merge(((Number) row[1]).intValue() / 10 * 10, ((Number) row[2]).longValue(), Long::sum);
            }
        }
        List<String> decadeLabels = new ArrayList<>();
        List<Long> decadeCounts = new ArrayList<>();
        decades.forEach((decade, n) -> {
            decadeLabels.add(decade + "s");
            decadeCounts.add(n);
        });
        r.byDecade = Charts.columns(decadeLabels, decadeCounts, fmt::group);

        // Money and replies, kept to the institution in scope
        long pledged = 0;
        Map<String, Long> perFund = new LinkedHashMap<>();
        for (Pledge p : pledges.findAll()) {
            if (inScope(p.getFund().getInstitution(), only)) {
                pledged += p.getAmountRupees();
                perFund.merge(p.getFund().getName(), p.getAmountRupees(), Long::sum);
            }
        }
        List<Object[]> fundRows = new ArrayList<>();
        perFund.forEach((fund, rupees) -> fundRows.add(new Object[] {fund, rupees}));
        fundRows.sort(BIGGEST_FIRST);
        r.byFund = Charts.bars(fundRows, 8, fmt::inr);
        long replies = 0;
        long coming = 0;
        Map<String, Long> perReunion = new LinkedHashMap<>();
        for (Rsvp reply : rsvps.findAll()) {
            if (inScope(reply.getReunion().getInstitution(), only)) {
                replies++;
                perReunion.merge(reply.getReunion().getTitle(), 1L, Long::sum);
                if (reply.isAttending()) {
                    coming++;
                }
            }
        }
        List<Object[]> reunionRows = new ArrayList<>();
        perReunion.forEach((reunion, n) -> reunionRows.add(new Object[] {reunion, n}));
        reunionRows.sort(BIGGEST_FIRST);
        r.byReunion = Charts.bars(reunionRows, 8, fmt::group);

        // Logins: how many members have one that works, how many of those can use a mobile code, and the desks
        long memberLogins = scope == null ? accounts.countByRole(Role.ALUMNUS) : accounts.countByRoleAndInstitution(Role.ALUMNUS, scope);
        long membersOn = scope == null ? accounts.countByRoleAndEnabledTrue(Role.ALUMNUS) : accounts.countByRoleAndEnabledTrueAndInstitution(Role.ALUMNUS, scope);
        long membersMobile = scope == null ? accounts.countByRoleAndMobileIsNotNull(Role.ALUMNUS) : accounts.countByRoleAndMobileIsNotNullAndInstitution(Role.ALUMNUS, scope);
        long desks = scope == null ? accounts.countByRole(Role.ADMIN) : accounts.countByRoleAndInstitution(Role.ADMIN, scope);
        long desksOn = scope == null ? accounts.countByRoleAndEnabledTrue(Role.ADMIN) : accounts.countByRoleAndEnabledTrueAndInstitution(Role.ADMIN, scope);
        r.logins = List.of(
                meter("Approved members who have a login", membersOn, members),
                meter("Member logins with a mobile number for the sign-in code", membersMobile, memberLogins),
                meter("Office desks switched on", desksOn, desks));

        // Posts in the tools, week by week. The tools are shared by every institution.
        LocalDate thisWeek = now.toLocalDate().with(java.time.temporal.TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY));
        LocalDate firstWeek = thisWeek.minusWeeks(WEEKS - 1);
        long[] perWeek = new long[WEEKS];
        for (LocalDateTime at : toolEntries.postedSince(firstWeek.atStartOfDay())) {
            int slot = (int) java.time.temporal.ChronoUnit.WEEKS.between(firstWeek, at.toLocalDate());
            if (slot >= 0 && slot < WEEKS) {
                perWeek[slot]++;
            }
        }
        List<String> weekLabels = new ArrayList<>();
        for (int i = 0; i < WEEKS; i++) {
            weekLabels.add(firstWeek.plusWeeks(i).format(DAY));
        }
        r.posting = Charts.columns(weekLabels, toList(perWeek), fmt::group);
        List<Charts.Meter> fundMeters = new ArrayList<>();
        for (Fund f : funds.findAllByOrderByFeaturedDescNameAsc()) {
            if (inScope(f.getInstitution(), only) && f.getGoalRupees() > 0) {
                fundMeters.add(new Charts.Meter(f.getName(), fmt.crore(f.getRaisedRupees()), fmt.crore(f.getGoalRupees()),
                        fmt.pct(f.getRaisedRupees(), f.getGoalRupees())));
            }
        }
        r.funds = fundMeters;

        // What the network uses. Tools and jobs are shared by every institution.
        List<Object[]> toolRows = new ArrayList<>();
        for (Object[] row : toolEntries.countsByTool()) {
            String key = String.valueOf(row[0]);
            toolRows.add(new Object[] {shelf.find(key).map(t -> t.name).orElse(key), row[1]});
        }
        toolRows.sort(BIGGEST_FIRST);
        r.byTool = Charts.bars(toolRows, 8, fmt::group);
        Map<String, Long> areas = new LinkedHashMap<>();
        for (Job job : jobs.findAll()) {
            areas.merge(job.getArea() == null || job.getArea().isBlank() ? "Other" : job.getArea(), 1L, Long::sum);
        }
        List<Object[]> areaRows = new ArrayList<>();
        areas.forEach((area, n) -> areaRows.add(new Object[] {area, n}));
        areaRows.sort(BIGGEST_FIRST);
        r.byJobArea = Charts.bars(areaRows, 8, fmt::group);

        // Headline numbers
        String change = recent == before ? "Level with the 30 days before"
                : (recent > before ? "+" + fmt.group(recent - before) : "-" + fmt.group(before - recent)) + " on the 30 days before";
        int direction = Long.compare(recent, before);
        if (r.platform) {
            long open = everyInstitution.stream().filter(Institution::isActive).count();
            r.stats.add(new Charts.Stat("Institutions", fmt.group(everyInstitution.size()), null, 0, open + " open for registration"));
            r.stats.add(new Charts.Stat("Admin logins", fmt.group(accounts.countByRole(Role.ADMIN)), null, 0, "Across every institution"));
        }
        r.stats.add(new Charts.Stat("Approved members", fmt.group(members), null, 0, fmt.group(waiting) + " waiting for approval"));
        r.stats.add(new Charts.Stat("Joined, last 30 days", fmt.group(recent), change, direction, null));
        if (!r.platform) {
            r.stats.add(new Charts.Stat("Reunion replies", fmt.group(replies), null, 0, fmt.group(coming) + " coming"));
            r.stats.add(new Charts.Stat("Pledged", fmt.inr(pledged), null, 0, "Recorded only; no payment is taken"));
        } else {
            r.stats.add(new Charts.Stat("Can sign in by mobile code", fmt.group(accounts.countByRoleAndMobileIsNotNull(Role.ALUMNUS)), null, 0,
                    "Member accounts with a number"));
            r.stats.add(new Charts.Stat("Pledged", fmt.inr(pledged), null, 0, fmt.group(replies) + " reunion replies"));
        }

        if (r.platform) {
            // The institutions side by side, and what the offices have been doing
            Map<Long, Long> admins = new LinkedHashMap<>();
            for (Object[] row : accounts.countByRoleForEachInstitution(Role.ADMIN)) {
                admins.put((Long) row[0], ((Number) row[1]).longValue());
            }
            List<InstitutionRow> rows = new ArrayList<>();
            List<Object[]> sizes = new ArrayList<>();
            for (Institution i : everyInstitution) {
                long[] mine = perInstitution.getOrDefault(i.getId(), new long[5]);
                int complete = mine[0] == 0 ? 0 : (int) Math.round((mine[2] + mine[3] + mine[4]) * 100.0 / (mine[0] * 3));
                rows.add(new InstitutionRow(i, mine[0], mine[1], admins.getOrDefault(i.getId(), 0L),
                        recentBy.getOrDefault(i.getId(), 0L), complete));
                sizes.add(new Object[] {i.getName(), mine[0]});
            }
            sizes.sort(BIGGEST_FIRST);
            r.institutions = rows;
            r.byInstitution = Charts.bars(sizes, 12, fmt::group);

            LocalDate today = now.toLocalDate();
            long[] perDay = new long[DAYS];
            for (OfficeLogEntry e : officeLog.findByAtGreaterThanEqual(today.minusDays(DAYS - 1).atStartOfDay())) {
                int slot = DAYS - 1 - (int) java.time.temporal.ChronoUnit.DAYS.between(e.getAt().toLocalDate(), today);
                if (slot >= 0 && slot < DAYS) {
                    perDay[slot]++;
                }
            }
            List<String> dayLabels = new ArrayList<>();
            for (int i = 0; i < DAYS; i++) {
                dayLabels.add(today.minusDays(DAYS - 1 - i).format(DAY));
            }
            r.activity = Charts.columns(dayLabels, toList(perDay), fmt::group);
        }
        return r;
    }

    private static final Comparator<Object[]> BIGGEST_FIRST = (a, b) -> {
        int byCount = Long.compare(((Number) b[1]).longValue(), ((Number) a[1]).longValue());
        return byCount != 0 ? byCount : String.valueOf(a[0]).compareToIgnoreCase(String.valueOf(b[0]));
    };

    /** Rows of (institution id, label, count) reduced to (label, count) for the scope, biggest first. */
    private static List<Object[]> merged(List<Object[]> rows, Long only) {
        Map<String, Long> sums = new LinkedHashMap<>();
        for (Object[] row : rows) {
            if (only == null || only.equals(row[0])) {
                sums.merge(String.valueOf(row[1]), ((Number) row[2]).longValue(), Long::sum);
            }
        }
        List<Object[]> out = new ArrayList<>();
        sums.forEach((label, n) -> out.add(new Object[] {label, n}));
        out.sort(BIGGEST_FIRST);
        return out;
    }

    private static boolean inScope(Institution owner, Long only) {
        return only == null || (owner != null && only.equals(owner.getId()));
    }

    private Charts.Meter meter(String label, long part, long whole) {
        return new Charts.Meter(label, fmt.group(part), fmt.group(whole), whole == 0 ? 0 : (int) Math.round(part * 100.0 / whole));
    }

    private static List<Long> toList(long[] values) {
        List<Long> out = new ArrayList<>(values.length);
        for (long v : values) {
            out.add(v);
        }
        return out;
    }
}
