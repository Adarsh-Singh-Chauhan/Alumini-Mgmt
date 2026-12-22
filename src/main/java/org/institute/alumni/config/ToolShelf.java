package org.institute.alumni.config;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Component;

/**
 * Every tool the association offers, in the groups the Tools page shows them in.
 * A tool either opens a page that already exists (LINK) or is a small board of its own:
 * a list people add to, a thread with replies, a poll, or a ledger. Adding a tool is one line here.
 */
@Component("tools")
public class ToolShelf {

    public enum Kind { LINK, BOARD, THREAD, POLL, LEDGER }

    public static final class Tool {
        public final String key;
        public final String group;
        public final String name;
        public final String blurb;
        public final Kind kind;
        public final String href;
        public final String tint;
        public final String icon;
        /** True when only the alumni office adds entries. */
        public boolean office;
        /** True when a member's entry waits for the office before it appears. */
        public boolean moderated;
        /** True when the list is shown to signed-in alumni only. */
        public boolean membersOnly;
        /** True when replies are leads for the office and are not shown to everyone. */
        public boolean privateReplies;
        public boolean dated;
        public String titleLabel = "Title";
        public String bodyLabel = "Details";
        public String tagLabel;
        public String placeLabel;
        public String linkLabel;
        public String noun = "entry";
        public String photo = "kahn_lawn";
        /** True for a tool the platform team made from the console. */
        public boolean made;
        /** The one institution a made tool is for; null when it is for every institution. */
        public Long onlyFor;

        Tool(String group, String key, String name, Kind kind, String href, String tint, String icon, String blurb) {
            this.group = group;
            this.key = key;
            this.name = name;
            this.kind = kind;
            this.href = href;
            this.tint = tint;
            this.icon = icon;
            this.blurb = blurb;
        }

        // These stay out of public reach on purpose: a public method with no arguments and a flag's name would be
        // read by the page templates as that flag's getter, and would switch the flag on while a page is drawn.
        Tool office() { office = true; return this; }
        Tool moderated() { moderated = true; return this; }
        Tool membersOnly() { membersOnly = true; return this; }
        Tool privateReplies() { privateReplies = true; return this; }
        Tool dated() { dated = true; return this; }
        Tool noun(String n) { noun = n; return this; }
        Tool photo(String p) { photo = p; return this; }
        Tool fields(String title, String body, String tag, String place, String link) {
            titleLabel = title; bodyLabel = body; tagLabel = tag; placeLabel = place; linkLabel = link;
            return this;
        }

        public String getPath() { return kind == Kind.LINK ? href : "/tools/" + key; }
        public boolean isBoard() { return kind != Kind.LINK; }
        public boolean isThread() { return kind == Kind.THREAD; }
        public boolean isPoll() { return kind == Kind.POLL; }
        public boolean isLedger() { return kind == Kind.LEDGER; }
        public String getSvg() {
            return "<svg viewBox=\"0 0 24 24\" focusable=\"false\">" + ICONS.getOrDefault(icon, ICONS.get("list")) + "</svg>";
        }
    }

    public static final class Group {
        public final String name;
        public final List<Tool> tools = new ArrayList<>();
        Group(String name) { this.name = name; }
    }

    /** Small drawings made for this site: plain shapes in the tile's own colour. */
    private static final Map<String, String> ICONS = Map.ofEntries(
        Map.entry("calendar", "<rect x='3' y='5' width='18' height='16' rx='3'/><path d='M8 3v4M16 3v4' stroke='currentColor' stroke-width='2' stroke-linecap='round'/><path d='M7 13h2M11 13h2M15 13h2M7 17h2M11 17h2' stroke='#fff' stroke-width='2' stroke-linecap='round'/>"),
        Map.entry("bars", "<path d='M5 20v-8M10 20V5M15 20v-6M20 20V9' stroke='currentColor' stroke-width='3' stroke-linecap='round'/>"),
        Map.entry("people", "<circle cx='9' cy='8' r='3.5'/><circle cx='17' cy='9' r='2.8'/><path d='M2.5 20c0-3.6 2.9-6 6.5-6s6.5 2.4 6.5 6z'/><path d='M16.2 14.2c3 .1 5.3 2 5.3 5.8h-4.2c0-2.2-.4-4.2-1.1-5.8z'/>"),
        Map.entry("chat", "<path d='M4 4h16a2 2 0 0 1 2 2v9a2 2 0 0 1-2 2h-8l-5 4v-4H4a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2z'/><path d='M7 9h10M7 12.5h6' stroke='#fff' stroke-width='1.8' stroke-linecap='round'/>"),
        Map.entry("briefcase", "<rect x='3' y='7' width='18' height='13' rx='2.5'/><path d='M9 7V5.5A1.5 1.5 0 0 1 10.5 4h3A1.5 1.5 0 0 1 15 5.5V7' fill='none' stroke='currentColor' stroke-width='2'/><path d='M3 12.5h18' stroke='#fff' stroke-width='1.6'/>"),
        Map.entry("medal", "<path d='M8 13l-2 8 6-3 6 3-2-8z'/><circle cx='12' cy='9' r='6.5'/><circle cx='12' cy='9' r='2.6' fill='#fff'/>"),
        Map.entry("lifebuoy", "<circle cx='12' cy='12' r='9'/><circle cx='12' cy='12' r='3.6' fill='#fff'/><path d='M12 3v5.4M12 15.6V21M3 12h5.4M15.6 12H21' stroke='#fff' stroke-width='2'/>"),
        Map.entry("shop", "<path d='M4 4h16l1.5 5a2.6 2.6 0 0 1-4.7 1.2 2.6 2.6 0 0 1-4.8 0 2.6 2.6 0 0 1-4.8 0A2.6 2.6 0 0 1 2.5 9z'/><path d='M5 13.5V20h14v-6.5' fill='none' stroke='currentColor' stroke-width='2.4'/><rect x='10' y='15' width='4' height='5'/>"),
        Map.entry("gift", "<rect x='3' y='9' width='18' height='4' rx='1'/><rect x='5' y='14' width='14' height='7' rx='1.5'/><path d='M12 9v12' stroke='#fff' stroke-width='2'/><path d='M12 9C10.5 4.5 5.5 5 7 8c.6 1.2 3 1 5 1zm0 0c1.5-4.5 6.5-4 5-1-.6 1.2-3 1-5 1z'/>"),
        Map.entry("flower", "<circle cx='12' cy='6.5' r='3'/><circle cx='17.2' cy='10.3' r='3'/><circle cx='15.2' cy='16.3' r='3'/><circle cx='8.8' cy='16.3' r='3'/><circle cx='6.8' cy='10.3' r='3'/><circle cx='12' cy='12' r='2.3' fill='#fff'/>"),
        Map.entry("flag", "<path d='M6 3v18' stroke='currentColor' stroke-width='2.4' stroke-linecap='round'/><path d='M7 4h12l-3 4.5 3 4.5H7z'/>"),
        Map.entry("image", "<rect x='3' y='5' width='18' height='14' rx='2.5'/><circle cx='8.5' cy='10' r='1.8' fill='#fff'/><path d='M5 17l5-5 3 3 2.5-2.5L19 16v1z' fill='#fff'/>"),
        Map.entry("search", "<circle cx='10.5' cy='10.5' r='6' fill='none' stroke='currentColor' stroke-width='2.6'/><path d='M15 15l5.5 5.5' stroke='currentColor' stroke-width='2.6' stroke-linecap='round'/>"),
        Map.entry("card", "<rect x='5' y='3' width='14' height='18' rx='2.5'/><circle cx='12' cy='9.5' r='2.5' fill='#fff'/><path d='M8.5 17c0-2 1.6-3.3 3.5-3.3s3.5 1.3 3.5 3.3z' fill='#fff'/>"),
        Map.entry("doc", "<path d='M6 3h8l5 5v11a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2z'/><path d='M8 12h8M8 16h6' stroke='#fff' stroke-width='1.8' stroke-linecap='round'/>"),
        Map.entry("folder", "<path d='M3 7a2 2 0 0 1 2-2h4l2 2h8a2 2 0 0 1 2 2v9a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z'/>"),
        Map.entry("book", "<path d='M3 5c3-1.2 6-1.2 8 .5V20c-2-1.6-5-1.7-8-.6zM21 5c-3-1.2-6-1.2-8 .5V20c2-1.6 5-1.7 8-.6z'/>"),
        Map.entry("list", "<path d='M9 6h11M9 12h11M9 18h11' stroke='currentColor' stroke-width='2.6' stroke-linecap='round'/><circle cx='4.5' cy='6' r='1.6'/><circle cx='4.5' cy='12' r='1.6'/><circle cx='4.5' cy='18' r='1.6'/>"),
        Map.entry("clipboard", "<rect x='5' y='4' width='14' height='17' rx='2.5'/><rect x='9' y='2.5' width='6' height='4' rx='1.5' fill='#fff' stroke='currentColor' stroke-width='1.5'/>"),
        Map.entry("personplus", "<circle cx='13' cy='8' r='4'/><path d='M5 21c0-4.4 3.6-7 8-7s8 2.6 8 7z'/><path d='M4.5 5.5v5M2 8h5' stroke='currentColor' stroke-width='2' stroke-linecap='round'/>"),
        Map.entry("grid", "<circle cx='6' cy='6' r='2'/><circle cx='12' cy='6' r='2'/><circle cx='18' cy='6' r='2'/><circle cx='6' cy='12' r='2'/><circle cx='12' cy='12' r='2'/><circle cx='18' cy='12' r='2'/><circle cx='6' cy='18' r='2'/><circle cx='12' cy='18' r='2'/><circle cx='18' cy='18' r='2'/>"),
        Map.entry("gear", "<path d='M12 2.5v4M12 17.5v4M2.5 12h4M17.5 12h4M5.3 5.3l2.8 2.8M15.9 15.9l2.8 2.8M18.7 5.3l-2.8 2.8M8.1 15.9l-2.8 2.8' stroke='currentColor' stroke-width='2.8' stroke-linecap='round'/><circle cx='12' cy='12' r='6.5'/><circle cx='12' cy='12' r='2.5' fill='#fff'/>"),
        Map.entry("globe", "<circle cx='12' cy='12' r='9'/><path d='M3 12h18M12 3c3.5 3 3.5 15 0 18M12 3c-3.5 3-3.5 15 0 18' fill='none' stroke='#fff' stroke-width='1.5'/>"),
        Map.entry("bulb", "<path d='M12 2.5a6.5 6.5 0 0 0-4 11.6V17h8v-2.9a6.5 6.5 0 0 0-4-11.6z'/><path d='M9.5 20.5h5' stroke='currentColor' stroke-width='2.2' stroke-linecap='round'/>"),
        Map.entry("megaphone", "<path d='M3 10v4h3l8 5V5l-8 5z'/><path d='M17.5 9c1.5 1.5 1.5 4.5 0 6' fill='none' stroke='currentColor' stroke-width='2' stroke-linecap='round'/>"),
        Map.entry("drop", "<path d='M12 3c4 5 6.5 8 6.5 11.5a6.5 6.5 0 0 1-13 0C5.5 11 8 8 12 3z'/>"),
        Map.entry("wallet", "<path d='M5 6l10-3v3'/><rect x='3' y='6' width='18' height='14' rx='3'/><circle cx='16.5' cy='13' r='1.7' fill='#fff'/>"),
        Map.entry("receipt", "<path d='M6 3h12v18l-3-2-3 2-3-2-3 2z'/><path d='M9 8h6M9 12h6' stroke='#fff' stroke-width='1.8' stroke-linecap='round'/>"),
        Map.entry("heart", "<path d='M12 20.5S3.5 15 3.5 9.2A4.7 4.7 0 0 1 12 6.4a4.7 4.7 0 0 1 8.5 2.8c0 5.8-8.5 11.3-8.5 11.3z'/>")
    );

    /** The built-in tools, as the constructor lists them. */
    private final List<Group> groups = new ArrayList<>();
    private final Map<String, Tool> byKey = new LinkedHashMap<>();
    /** Built-in tools plus the made ones: what every page reads. Swapped whole when a made tool changes. */
    private volatile List<Group> allGroups = List.of();
    private volatile Map<String, Tool> allByKey = Map.of();

    public static final List<String> TINTS = List.of("indigo", "green", "amber", "pink", "sky", "violet", "red", "slate");

    public ToolShelf() {
        String g = "Start here";
        link(g, "invite", "Invite", "/tools/invite", "indigo", "personplus", "Bring a classmate in.");
        link(g, "page", "Page", "/platform", "green", "globe", "What this association is and does.");

        g = "Everyday";
        link(g, "mentorship", "Mentorship", "/mentors", "indigo", "bulb", "Alumni who have offered their time.");
        board(g, "local-issues", "Local issues", Kind.BOARD, "green", "megaphone", "Notices and calls for help from alumni in your city.")
            .moderated().noun("notice").photo("mumbai_university").fields("What is it about", "Details", "Kind, such as help needed or notice", "City", null);
        board(g, "blood-donors", "Blood donors", Kind.BOARD, "amber", "drop", "Alumni who can be called when someone needs blood.")
            .membersOnly().noun("donor").photo("dorms").fields("Your name", "How to reach you", "Blood group", "City", null);

        g = "Money";
        link(g, "payments", "Payments", "/tools/payments", "pink", "wallet", "Your pledges and their references.");
        board(g, "expense-ledger", "Expense ledger", Kind.LEDGER, "sky", "receipt", "Every rupee the association takes in and spends, in the open.")
            .office().dated().noun("line").photo("library").fields("What it was for", "Note", null, null, null);
        link(g, "fundraising", "Fundraising", "/giving", "violet", "heart", "Funds started by batches.");

        g = "Together";
        link(g, "events", "Events", "/reunions", "red", "calendar", "Reunions, past and coming.");
        board(g, "polls", "Polls", Kind.POLL, "slate", "bars", "Quick questions the office puts to everyone. One vote each.")
            .office().noun("poll").photo("iim_bangalore").fields("Question", "A line of background", null, null, null);
        link(g, "meetups", "Meetups", "/chapters", "indigo", "people", "Chapter meets in twenty cities.");
        board(g, "chats", "Batch and city chats", Kind.THREAD, "green", "chat", "Topics for a batch or a city, open to signed-in alumni.")
            .membersOnly().noun("topic").photo("corridor").fields("Topic", "First message", "Room, such as Batch 2012 or Pune", null, null);
        board(g, "meetings", "Meetings", Kind.BOARD, "amber", "briefcase", "Agendas and minutes of the association's meetings.")
            .office().dated().noun("meeting").photo("faculty_block").fields("Meeting", "Agenda or minutes", null, "Where", null);
        board(g, "elections", "Elections", Kind.POLL, "pink", "medal", "Posts that members elect. One vote each; the choice is not recorded against your name.")
            .office().noun("election").photo("rajabai").fields("Post being elected", "About this election", null, null, null);
        link(g, "jobs", "Jobs and referrals", "/jobs", "sky", "briefcase", "Roles posted by alumni.");
        board(g, "ask", "Ask the alumni", Kind.THREAD, "violet", "lifebuoy", "Ask a question; someone who has been there answers.")
            .noun("question").photo("iisc").fields("Your question", "Background", "Topic", null, null);
        board(g, "businesses", "Alumni businesses", Kind.BOARD, "red", "shop", "Businesses run by alumni, listed by sector and city.")
            .moderated().noun("business").photo("mumbai_university").fields("Business name", "What it does", "Sector", "City", "Website");
        board(g, "give-back", "Give back", Kind.BOARD, "slate", "gift", "Offers of time and help to students and the institute.")
            .moderated().noun("offer").photo("kahn_plaza").fields("What you can offer", "Details", "Kind, such as a guest lecture or an internship", null, null);
        board(g, "memoriam", "In memoriam", Kind.BOARD, "indigo", "flower", "Alumni we have lost, remembered by the association.")
            .office().noun("remembrance").photo("arch").fields("Name", "A few words", "Programme and batch", null, null);
        board(g, "milestones", "Milestones", Kind.BOARD, "green", "flag", "Awards, appointments and firsts. The home page shows the latest.")
            .moderated().noun("milestone").photo("iim_indore").fields("Headline", "The story", "Kind, such as chapters, giving or startups", "City", null);
        link(g, "albums", "Photo albums", "/tools/albums", "amber", "image", "Campuses and cities, in photographs.");

        g = "Records and help";
        link(g, "members", "Members", "/directory", "green", "people", "The directory.");
        link(g, "batches", "Batch directory", "/tools/batches", "amber", "people", "Every batch, with its members.");
        board(g, "missing", "Missing batchmates", Kind.THREAD, "pink", "search", "Alumni the office has lost touch with. If you know where they are, say so.")
            .office().privateReplies().noun("name").photo("kahn_night").fields("Name", "What we know", "Programme and batch", "Last known city", null);
        link(g, "card", "Alumni card", "/tools/card", "sky", "card", "Your membership card.");
        board(g, "documents", "Documents", Kind.BOARD, "violet", "doc", "The association's own papers.")
            .office().noun("document").photo("library").fields("Document", "What it is", "Type", null, "Link");
        board(g, "resources", "Resources", Kind.BOARD, "red", "folder", "Useful things collected for alumni.")
            .office().noun("resource").photo("library").fields("Resource", "What it is", "Type", null, "Link");
        link(g, "user-guide", "User guide", "/guide", "slate", "book", "How to use this site.");
        link(g, "features", "Features", "/platform", "indigo", "list", "Everything this platform does.");
        board(g, "guidelines", "Guidelines", Kind.BOARD, "green", "clipboard", "The few rules that keep this a good place.")
            .office().noun("guideline").photo("bhu").fields("Guideline", "What it says", null, null, null);

        g = "Admin";
        link(g, "requests", "Requests", "/admin", "sky", "personplus", "Registrations and notes waiting.");
        link(g, "reports", "Reports", "/admin/insights", "violet", "bars", "Figures and exports.");
        link(g, "tool-shelf", "Tool shelf", "/admin/tools", "red", "grid", "Posts waiting, tool by tool.");
        link(g, "activity-log", "Activity log", "/admin/log", "slate", "list", "Who did what, and when.");
        link(g, "settings", "Settings", "/admin/settings", "indigo", "gear", "Identity and home page figures.");
        setMade(List.of());
    }

    /** A tool made from the console. Its key must not be one of the built-in keys. */
    public static Tool made(String group, String key, String name, Kind kind, String tint, String icon, String blurb,
            boolean officeOnly, boolean readFirst, boolean signedInOnly, String noun, Long onlyFor,
            String titleLabel, String bodyLabel, String tagLabel, String placeLabel, String linkLabel) {
        Tool tool = new Tool(group, key, name, kind == Kind.LINK ? Kind.BOARD : kind, null, tint, icon, blurb);
        tool.made = true;
        tool.office = officeOnly;
        tool.moderated = readFirst && !officeOnly;
        tool.membersOnly = signedInOnly;
        tool.noun = noun;
        tool.onlyFor = onlyFor;
        tool.fields(titleLabel, bodyLabel, tagLabel, placeLabel, linkLabel);
        return tool;
    }

    /** Replaces the made tools. They follow the built-in ones; a new group goes before the Admin group. */
    public synchronized void setMade(List<Tool> made) {
        List<Group> all = new ArrayList<>();
        Map<String, Tool> keys = new LinkedHashMap<>(byKey);
        for (Group g : groups) {
            Group copy = new Group(g.name);
            copy.tools.addAll(g.tools);
            all.add(copy);
        }
        for (Tool tool : made) {
            if (keys.containsKey(tool.key)) {
                continue;
            }
            Group group = all.stream().filter(x -> x.name.equals(tool.group)).findFirst().orElse(null);
            if (group == null) {
                group = new Group(tool.group);
                int admin = 0;
                while (admin < all.size() && !all.get(admin).name.equals("Admin")) { admin++; }
                all.add(admin, group);
            }
            group.tools.add(tool);
            keys.put(tool.key, tool);
        }
        allByKey = keys;
        allGroups = List.copyOf(all);
    }

    /** True for a key the built-in tools already use. */
    public boolean isBuiltIn(String key) { return byKey.containsKey(key); }

    /** The names of the small drawings a tool can wear. */
    public List<String> getIconNames() { return ICONS.keySet().stream().sorted().toList(); }

    public static String svg(String icon) {
        return "<svg viewBox=\"0 0 24 24\" focusable=\"false\">" + ICONS.getOrDefault(icon, ICONS.get("list")) + "</svg>";
    }

    private Tool link(String group, String key, String name, String href, String tint, String icon, String blurb) {
        return put(new Tool(group, key, name, Kind.LINK, href, tint, icon, blurb));
    }

    private Tool board(String group, String key, String name, Kind kind, String tint, String icon, String blurb) {
        return put(new Tool(group, key, name, kind, null, tint, icon, blurb));
    }

    private Tool put(Tool tool) {
        Group group = groups.stream().filter(x -> x.name.equals(tool.group)).findFirst().orElseGet(() -> {
            Group made = new Group(tool.group);
            groups.add(made);
            return made;
        });
        group.tools.add(tool);
        byKey.put(tool.key, tool);
        return tool;
    }

    /** The ten tools the home page shows. */
    public List<Tool> getFeatured() {
        return List.of("mentorship", "jobs", "fundraising", "events", "polls", "elections", "chats", "blood-donors", "businesses", "card")
                .stream().map(key -> byKey.get(key)).toList();
    }

    public List<Group> getGroups() { return allGroups; }
    public Optional<Tool> find(String key) { return Optional.ofNullable(allByKey.get(key)); }
    public int getCount() { return allByKey.size(); }
    public List<Tool> getBoards() { return allByKey.values().stream().filter(tool -> tool.isBoard()).toList(); }
    public List<Tool> getAll() { return List.copyOf(allByKey.values()); }
}
