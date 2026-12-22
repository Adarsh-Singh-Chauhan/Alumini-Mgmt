package org.institute.alumni.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.LongFunction;

/**
 * The shapes the reports pages draw: stat tiles, ranked bars, columns, lines, meters and one whole split into parts. Each one holds its
 * numbers and where its marks go (as percentages of the plot), so the page only has to place them.
 */
public final class Charts {

    private Charts() {
    }

    /** One headline number, with an optional change against an earlier period. */
    public static final class Stat {
        public final String label;
        public final String value;
        /** For example "+4 on the 30 days before"; null when there is nothing to compare. */
        public final String delta;
        /** 1 when the change is upward, -1 downward, 0 level or none. */
        public final int direction;
        public final String note;

        public Stat(String label, String value, String delta, int direction, String note) {
            this.label = label;
            this.value = value;
            this.delta = delta;
            this.direction = direction;
            this.note = note;
        }
    }

    /** One row of a ranked list: a name, its count, its share of the whole, and a bar length from 0 to 100. */
    public static final class Bar {
        public final String label;
        public final long value;
        public final String shown;
        public final int share;
        public final double size;

        Bar(String label, long value, String shown, int share, double size) {
            this.label = label;
            this.value = value;
            this.shown = shown;
            this.share = share;
            this.size = size;
        }
    }

    /** One ratio against its own whole: records with an email, a fund against its goal. */
    public static final class Meter {
        public final String label;
        public final String shown;
        public final String whole;
        public final int pct;

        public Meter(String label, String shown, String whole, int pct) {
            this.label = label;
            this.shown = shown;
            this.whole = whole;
            this.pct = Math.max(0, Math.min(100, pct));
        }
    }

    /** A line across the plot at a round number. */
    public static final class Tick {
        public final double at;
        public final String label;

        Tick(double at, String label) {
            this.at = at;
            this.label = label;
        }
    }

    public static final class Column {
        public final String label;
        public final long value;
        public final String shown;
        public final double height;
        /** Whether the value is printed on the cap. Only some are, so the chart stays quiet. */
        public final boolean capped;
        /** Whether the name is printed under the column on narrow screens too. */
        public final boolean named;

        Column(String label, long value, String shown, double height, boolean capped, boolean named) {
            this.label = label;
            this.value = value;
            this.shown = shown;
            this.height = height;
            this.capped = capped;
            this.named = named;
        }
    }

    public static final class ColumnChart {
        public final List<Column> columns;
        public final List<Tick> ticks;
        public final long total;

        ColumnChart(List<Column> columns, List<Tick> ticks, long total) {
            this.columns = columns;
            this.ticks = ticks;
            this.total = total;
        }

        public boolean isEmpty() {
            return total == 0;
        }
    }

    /** One line. Its colour slot follows the thing it stands for, not its rank; slot 0 is the grey "other" line. */
    public static final class Series {
        public final String name;
        public final int slot;
        public final List<Long> values;
        public final List<String> shown;
        public final String points;
        public final String area;
        public final double endAt;
        public final long total;

        Series(String name, int slot, List<Long> values, List<String> shown, String points, String area, double endAt, long total) {
            this.name = name;
            this.slot = slot;
            this.values = values;
            this.shown = shown;
            this.points = points;
            this.area = area;
            this.endAt = endAt;
            this.total = total;
        }
    }

    /** A place along the bottom of a line chart. */
    public static final class Mark {
        public final String label;
        public final String full;
        public final double at;

        Mark(String label, String full, double at) {
            this.label = label;
            this.full = full;
            this.at = at;
        }
    }

    public static final class LineChart {
        public final List<Mark> marks;
        public final List<Tick> ticks;
        public final List<Series> series;
        public final long total;

        LineChart(List<Mark> marks, List<Tick> ticks, List<Series> series, long total) {
            this.marks = marks;
            this.ticks = ticks;
            this.series = series;
            this.total = total;
        }

        public boolean isEmpty() {
            return total == 0;
        }

        public boolean isSingle() {
            return series.size() == 1;
        }
    }

    /** One part of a whole. Its colour slot follows the thing it stands for, not its size; slot 0 is the grey "other" part. */
    public static final class Part {
        public final String label;
        public final long value;
        public final String shown;
        public final int share;
        public final int slot;
        /** Whether the block is wide enough to carry its share in print. A narrow one leaves it to the legend. */
        public final boolean lettered;

        Part(String label, long value, String shown, int share, int slot, boolean lettered) {
            this.label = label;
            this.value = value;
            this.shown = shown;
            this.share = share;
            this.slot = slot;
            this.lettered = lettered;
        }
    }

    /** One whole split into a few parts, drawn as a single segmented bar. */
    public static final class Split {
        public final List<Part> parts;
        public final long total;
        public final String totalShown;
        /** The whole chart in one sentence, for a screen reader. */
        public final String said;

        Split(List<Part> parts, long total, String totalShown, String said) {
            this.parts = parts;
            this.total = total;
            this.totalShown = totalShown;
            this.said = said;
        }

        public boolean isEmpty() {
            return total == 0;
        }
    }

    /** What goes into a split: a name, its amount and its colour slot. */
    public record Share(String name, long value, int slot) {
    }

    /**
     * One whole split into its parts, in the order given. A part at zero is left out; a part under an eighth
     * of the whole is too narrow to print its share on, so the legend carries it.
     */
    public static Split split(List<Share> shares, LongFunction<String> format, String unit) {
        long total = 0;
        for (Share s : shares) {
            total += Math.max(0, s.value());
        }
        List<Part> parts = new ArrayList<>();
        StringBuilder said = new StringBuilder();
        for (Share s : shares) {
            if (s.value() <= 0) {
                continue;
            }
            int share = (int) Math.round(s.value() * 100.0 / total);
            parts.add(new Part(s.name(), s.value(), format.apply(s.value()), share, s.slot(), share >= 12));
            if (said.length() > 0) {
                said.append("; ");
            }
            said.append(s.name()).append(' ').append(format.apply(s.value())).append(' ').append(unit).append(", ").append(share).append('%');
        }
        return new Split(parts, total, format.apply(total), said.toString());
    }

    /** What goes into a line chart: a name, a colour slot and one number per place along the bottom. */
    public record Input(String name, int slot, List<Long> values) {
    }

    /**
     * A round number at or above the largest value, chosen so four equal steps reach it.
     * 3 gives 4, 37 gives 40, 130 gives 200.
     */
    public static long ceiling(long max) {
        if (max <= 4) {
            return 4;
        }
        double quarter = max / 4.0;
        double power = Math.pow(10, Math.floor(Math.log10(quarter)));
        for (double m : new double[] {1, 2, 2.5, 5, 10}) {
            double step = m * power;
            if (step >= quarter && step == Math.rint(step)) {
                return (long) step * 4;
            }
        }
        return (long) (10 * power) * 4;
    }

    private static List<Tick> ticks(long top, LongFunction<String> format) {
        List<Tick> out = new ArrayList<>();
        for (int i = 0; i <= 4; i++) {
            out.add(new Tick(i * 25.0, format.apply(top / 4 * i)));
        }
        return out;
    }

    /** Ranked rows, largest first as given. Bars are sized against the largest; shares against the whole list. */
    public static List<Bar> bars(List<Object[]> rows, int limit, LongFunction<String> format) {
        long total = 0;
        long max = 1;
        for (Object[] row : rows) {
            long n = ((Number) row[1]).longValue();
            total += n;
            max = Math.max(max, n);
        }
        List<Bar> out = new ArrayList<>();
        for (Object[] row : rows) {
            if (out.size() >= limit) {
                break;
            }
            long n = ((Number) row[1]).longValue();
            out.add(new Bar(String.valueOf(row[0]), n, format.apply(n), total == 0 ? 0 : (int) Math.round(n * 100.0 / total),
                    Math.max(n == 0 ? 0 : 1.5, n * 100.0 / max)));
        }
        return out;
    }

    /**
     * Columns in the order given. With few columns every cap carries its value; with many, only the tallest
     * and the last do, and the rest are read from the axis, the tooltip or the table.
     */
    public static ColumnChart columns(List<String> labels, List<Long> values, LongFunction<String> format) {
        long max = 0;
        long total = 0;
        int tallest = 0;
        for (int i = 0; i < values.size(); i++) {
            total += values.get(i);
            if (values.get(i) > max) {
                max = values.get(i);
                tallest = i;
            }
        }
        long top = ceiling(max);
        boolean few = values.size() <= 8;
        int every = values.size() <= 8 ? 1 : (values.size() <= 16 ? 2 : 5);
        List<Column> columns = new ArrayList<>();
        for (int i = 0; i < values.size(); i++) {
            long v = values.get(i);
            boolean capped = v > 0 && (few || i == tallest || i == values.size() - 1);
            boolean named = (values.size() - 1 - i) % every == 0;
            columns.add(new Column(labels.get(i), v, format.apply(v), v * 100.0 / top, capped, named));
        }
        return new ColumnChart(columns, ticks(top, format), total);
    }

    /** Lines over the same places along the bottom. Every line shares one scale that starts at zero. */
    public static LineChart lines(List<String> labels, List<String> fullLabels, List<Input> inputs, LongFunction<String> format) {
        long max = 0;
        long total = 0;
        for (Input in : inputs) {
            for (long v : in.values()) {
                max = Math.max(max, v);
                total += v;
            }
        }
        long top = ceiling(max);
        int n = labels.size();
        List<Mark> marks = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            marks.add(new Mark(labels.get(i), fullLabels.get(i), n == 1 ? 50 : i * 100.0 / (n - 1)));
        }
        List<Series> series = new ArrayList<>();
        for (Input in : inputs) {
            StringBuilder points = new StringBuilder();
            List<String> shown = new ArrayList<>();
            long sum = 0;
            double y = 100;
            for (int i = 0; i < n; i++) {
                long v = in.values().get(i);
                sum += v;
                y = 100 - v * 100.0 / top;
                if (i > 0) {
                    points.append(' ');
                }
                points.append(number(marks.get(i).at)).append(',').append(number(y));
                shown.add(format.apply(v));
            }
            String area = points + " 100,100 0,100";
            series.add(new Series(in.name(), in.slot(), in.values(), shown, points.toString(), area, 100 - y, sum));
        }
        return new LineChart(marks, ticks(top, format), series, total);
    }

    private static String number(double d) {
        return String.format(Locale.ROOT, "%.2f", d);
    }
}
