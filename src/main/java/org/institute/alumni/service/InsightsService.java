package org.institute.alumni.service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.institute.alumni.repository.AlumnusRepository;
import org.springframework.stereotype.Service;

/** The figures behind the reports page. Each is a grouped count done by the database. */
@Service
public class InsightsService {

    /** One row of a report: a label, how many, its share of the whole, and a bar length from 0 to 1. */
    public static final class Slice {
        public final String label;
        public final long count;
        public final int share;
        public final double bar;

        Slice(String label, long count, int share, double bar) {
            this.label = label;
            this.count = count;
            this.share = share;
            this.bar = bar;
        }
    }

    private final AlumnusRepository alumni;

    public InsightsService(AlumnusRepository alumni) {
        this.alumni = alumni;
    }

    public List<Slice> byProgramme() { return slices(alumni.countByProgramme(), 20); }
    public List<Slice> byCountry() { return slices(alumni.countByCountry(), 10); }
    public List<Slice> byCity() { return slices(alumni.countByCity(), 10); }
    public List<Slice> byEmployer() { return slices(alumni.countByCompany(), 10); }

    public List<Slice> byDecade() {
        Map<String, Long> decades = new LinkedHashMap<>();
        for (Object[] row : alumni.countByBatchYear()) {
            int year = ((Number) row[0]).intValue();
            decades.merge((year / 10 * 10) + "s", ((Number) row[1]).longValue(), (a, b) -> a + b);
        }
        List<Object[]> rows = new ArrayList<>();
        decades.forEach((label, count) -> rows.add(new Object[] {label, count}));
        return slices(rows, 20);
    }

    /** How much of each record is filled in: the office's measure of how stale the list is. */
    public List<Slice> completeness() {
        long total = Math.max(1, alumni.countByApprovedTrue());
        List<Object[]> rows = new ArrayList<>();
        rows.add(new Object[] {"Email on record", alumni.countByApprovedTrueAndEmailIsNotNull()});
        rows.add(new Object[] {"Employer on record", alumni.countByApprovedTrueAndCompanyIsNotNull()});
        rows.add(new Object[] {"Phone on record", alumni.countByApprovedTrueAndPhoneIsNotNull()});
        List<Slice> out = new ArrayList<>();
        for (Object[] row : rows) {
            long n = (Long) row[1];
            out.add(new Slice((String) row[0], n, (int) Math.round(n * 100.0 / total), n / (double) total));
        }
        return out;
    }

    private List<Slice> slices(List<Object[]> rows, int limit) {
        long total = 0;
        long max = 1;
        for (Object[] row : rows) {
            long n = ((Number) row[1]).longValue();
            total += n;
            max = Math.max(max, n);
        }
        List<Slice> out = new ArrayList<>();
        for (Object[] row : rows) {
            if (out.size() >= limit) { break; }
            long n = ((Number) row[1]).longValue();
            out.add(new Slice(String.valueOf(row[0]), n, total == 0 ? 0 : (int) Math.round(n * 100.0 / total), n / (double) max));
        }
        return out;
    }
}
