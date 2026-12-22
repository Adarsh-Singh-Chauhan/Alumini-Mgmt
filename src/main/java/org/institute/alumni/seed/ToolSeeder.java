package org.institute.alumni.seed;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.institute.alumni.domain.Alumnus;
import org.institute.alumni.domain.ToolEntry;
import org.institute.alumni.domain.ToolOption;
import org.institute.alumni.domain.ToolReply;
import org.institute.alumni.repository.AlumnusRepository;
import org.institute.alumni.repository.ToolEntryRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/** Fills the tools with invented entries on first start, so no board opens empty. Runs after the main seeder. */
@Component
@Order(2)
public class ToolSeeder implements CommandLineRunner {

    private final ToolEntryRepository entries;
    private final AlumnusRepository alumni;
    private List<Alumnus> people;
    private int next;
    private int age;

    public ToolSeeder(ToolEntryRepository entries, AlumnusRepository alumni) {
        this.entries = entries;
        this.alumni = alumni;
    }

    @Override
    public void run(String... args) {
        people = alumni.findByApprovedTrueOrderByFullNameAsc();
        if (entries.count() > 0 || people.size() < 60) {
            // A database seeded by an earlier version gets the stories added since; nothing else is touched.
            if (entries.count() > 0) {
                milestones();
            }
            return;
        }
        localIssues();
        bloodDonors();
        ledger();
        polls();
        chats();
        meetings();
        elections();
        questions();
        businesses();
        giveBack();
        memoriam();
        milestones();
        missing();
        papers();
        guidelines();
    }

    private Alumnus someone() {
        next = (next + 17) % people.size();
        return people.get(next);
    }

    private static String batchOf(Alumnus a) {
        return a.getProgramme().getCode() + " " + a.getBatch().getYear();
    }

    private ToolEntry entry(String tool, String title, String body, String tag, String place) {
        ToolEntry e = new ToolEntry();
        e.setTool(tool);
        e.setTitle(title);
        e.setBody(body);
        e.setTag(tag);
        e.setPlace(place);
        e.setAuthorName("Alumni office");
        e.setApproved(true);
        age += 3;
        e.setCreatedAt(LocalDateTime.now().minusDays(age % 80).minusHours(age % 7));
        return e;
    }

    private ToolEntry by(ToolEntry e, Alumnus author) {
        e.setAuthor(author);
        e.setAuthorName(author.getFullName());
        return e;
    }

    private void reply(ToolEntry e, String text) {
        e.getReplies().add(new ToolReply(e, someone().getFullName(), text));
    }

    private void localIssues() {
        entries.save(by(entry("local-issues", "Help needed: a flat for a batchmate moving to Pune",
                "Joining a new job in Hinjewadi on the 1st. Looking for a one-bedroom flat near Baner or Wakad. If you know a good broker or a landlord, please write.",
                "Help needed", "Pune"), someone()));
        entries.save(by(entry("local-issues", "Blood needed this week: O negative, Bengaluru",
                "For the father of a 2014 batchmate, in a hospital near Indiranagar. Donors on the Blood donors list in Bengaluru, please check your phones.",
                "Urgent", "Bengaluru"), someone()));
        entries.save(by(entry("local-issues", "Indore chapter is collecting winter blankets",
                "We are collecting new blankets for night shelters in Indore until the 10th. Drop them at the chapter meet, or tell us and a volunteer will come to you.",
                "Notice", "Indore"), someone()));
        entries.save(by(entry("local-issues", "Weekend teachers wanted for a government school in Chennai",
                "Two hours on Saturday mornings, teaching basic coding to Class 8 students in Adyar. Six alumni have signed up; we need four more.",
                "Volunteers", "Chennai"), someone()));
        ToolEntry waiting = by(entry("local-issues", "Guest speaker needed for a school careers day in Kolkata",
                "A school in Salt Lake has asked for an engineer to speak to Class 11 students about careers in software. Any Saturday in February.",
                "Volunteers", "Kolkata"), someone());
        waiting.setApproved(false);
        entries.save(waiting);
    }

    private void bloodDonors() {
        String[] groups = {"O positive", "B positive", "A positive", "O negative", "AB positive", "A negative", "B negative"};
        for (int i = 0; i < groups.length; i++) {
            Alumnus a = someone();
            ToolEntry e = entry("blood-donors", a.getFullName(), "Ready to donate at short notice. Reach me through my directory profile, or ask the "
                    + a.getCity() + " chapter convenor to call me.", groups[i], a.getCity());
            entries.save(by(e, a));
        }
    }

    private void ledger() {
        Object[][] lines = {
            {"Annual membership contributions", 18_40_000L, 70, "1,840 members paid this year's contribution of \u20B91,000."},
            {"Silver jubilee reunion: registration fees", 12_60_000L, 55, null},
            {"Reunion venue, food and tents (advance)", -6_20_000L, 48, "Paid to the campus estate office and the caterer."},
            {"Alumni magazine: printing and post, winter issue", -2_14_000L, 40, null},
            {"Grants to the twenty chapters", -4_00_000L, 33, "\u20B920,000 to each chapter for the year's meets."},
            {"Donation for the computing lab", 5_00_000L, 26, "From the Class of 1999."},
            {"Travel grants for students presenting papers", -3_50_000L, 19, "Fourteen students, to conferences in India."},
            {"Website hosting and domain, one year", -96_000L, 12, null},
            {"Startup demo day: stalls, sound and food", -1_80_000L, 5, "Twenty student teams showed their work to alumni investors."},
        };
        for (Object[] line : lines) {
            ToolEntry e = entry("expense-ledger", (String) line[0], (String) line[3], null, null);
            e.setAmountRupees((Long) line[1]);
            e.setOnDate(LocalDate.now().minusDays((Integer) line[2]));
            entries.save(e);
        }
    }

    private void poll(String tool, String title, String body, Object... choices) {
        ToolEntry e = entry(tool, title, body, null, null);
        for (int i = 0; i < choices.length; i += 2) {
            e.getOptions().add(new ToolOption(e, (String) choices[i], (Integer) choices[i + 1]));
        }
        entries.save(e);
    }

    private void polls() {
        poll("polls", "Which month is best for the all-batch reunion?", "We will book the campus for the month that gets the most votes.",
                "December", 142, "January", 318, "February", 97);
        poll("polls", "Should the alumni magazine stay in print?", "Printing and post cost about \u20B96 lakh a year.",
                "Print and online, as now", 201, "Online only", 164, "Print only for those who ask", 88);
        poll("polls", "Which city should get the next chapter in India?", "A chapter needs thirty members and two volunteers to start.",
                "Indore", 121, "Bhopal", 64, "Coimbatore", 58, "Guwahati", 47, "Nagpur", 39);
    }

    private void chats() {
        ToolEntry a = by(entry("chats", "Who is coming to campus in January?", "Booking train tickets this week. Say yes here so we can ask for hostel rooms together.", "Batch 2012", null), someone());
        reply(a, "Coming from Hyderabad with family. Two rooms if possible.");
        reply(a, "Yes. Flying in from Singapore on the 22nd.");
        reply(a, "Count me in. I will bring the old batch T-shirts.");
        entries.save(a);
        ToolEntry b = by(entry("chats", "Sunday breakfast meet, Pune", "Vaishali on FC Road at nine. Juniors who have just moved to Pune are most welcome.", "Pune", null), someone());
        reply(b, "Will be there. Bringing two batchmates from 2019.");
        reply(b, "Can we also do one in Hinjewadi next month?");
        entries.save(b);
        ToolEntry c = by(entry("chats", "Photos from the old mess, 1996", "Found a full album while shifting house. Uploading them to Photo albums through the office this week.", "Batch 1996", null), someone());
        reply(c, "Please do. I have not seen a photo of the mess in twenty years.");
        entries.save(c);
        ToolEntry d = by(entry("chats", "New in Bengaluru? Say hello here", "Tell us where you work and where you stay. Someone from the chapter will add you to the area group.", "Bengaluru", null), someone());
        reply(d, "Joined a startup in Koramangala last week. Staying in HSR Layout.");
        reply(d, "Welcome. The HSR group meets on the first Saturday.");
        entries.save(d);
    }

    private void meetings() {
        ToolEntry agm = entry("meetings", "Annual general meeting", "Agenda: the year's accounts, the chapter grants, the election schedule, and the plan for the startup demo day. Every member may attend and vote.", null, "Seminar hall, main campus");
        agm.setOnDate(LocalDate.now().plusDays(24));
        entries.save(agm);
        ToolEntry exec = entry("meetings", "Executive committee, third quarter", "Minutes: approved \u20B94 lakh in chapter grants; agreed to open a chapter in Indore; asked the office to move reunion replies fully online.", null, "Video call");
        exec.setOnDate(LocalDate.now().minusDays(38));
        entries.save(exec);
        ToolEntry conv = entry("meetings", "Chapter convenors' call", "Minutes: every chapter will hold at least four meets a year and post them on this site two weeks ahead.", null, "Video call");
        conv.setOnDate(LocalDate.now().minusDays(66));
        entries.save(conv);
    }

    private void elections() {
        Alumnus a = someone();
        Alumnus b = someone();
        Alumnus c = someone();
        poll("elections", "President of the alumni association", "Term: two years. Voting closes on the day of the annual general meeting. Each member has one vote.",
                a.getFullName() + " (" + batchOf(a) + ", " + a.getCity() + ")", 412,
                b.getFullName() + " (" + batchOf(b) + ", " + b.getCity() + ")", 377,
                c.getFullName() + " (" + batchOf(c) + ", " + c.getCity() + ")", 198);
        Alumnus d = someone();
        Alumnus e = someone();
        poll("elections", "Treasurer of the alumni association", "Term: two years. The treasurer keeps the Expense ledger on this site up to date.",
                d.getFullName() + " (" + batchOf(d) + ", " + d.getCity() + ")", 503,
                e.getFullName() + " (" + batchOf(e) + ", " + e.getCity() + ")", 441);
    }

    private void questions() {
        ToolEntry a = by(entry("ask", "Service company to product company after three years: how?", "I work on Java support projects. What should I learn and build to get interviews at product companies in Bengaluru or Hyderabad?", "Careers", null), someone());
        reply(a, "Pick one backend stack and build two real projects with users. Then practise data structures for two months. That is what worked for me.");
        reply(a, "Ask alumni at the company for a referral through the Jobs page. A referral gets your resume read.");
        entries.save(a);
        ToolEntry b = by(entry("ask", "GATE or a job in final year?", "I have a campus offer of \u20B98 lakh a year. Should I still write GATE for M.Tech or a PSU?", "Higher studies", null), someone());
        reply(b, "Take the job and write GATE anyway. A good rank keeps both doors open for three years.");
        entries.save(b);
        ToolEntry c = by(entry("ask", "How do I register a startup while still a student?", "Two of us have a working app with paying users. Do we need a private limited company before we apply to the seed fund?", "Startups", null), someone());
        reply(c, "No. The seed fund takes applications from student teams. Register the company only when money is about to come in. Talk to a mentor under Starting up.");
        entries.save(c);
        ToolEntry d = by(entry("ask", "Moving to Germany for a master's: what should I know?", "Admits from two universities. Worried about the language and part-time work.", "Careers abroad", null), someone());
        reply(d, "Start German now, even one hour a day. The Berlin alumni group will help you with housing; write to them from the Chapters page.");
        entries.save(d);
    }

    private void businesses() {
        Object[][] list = {
            {"Tidewater Analytics", "Data dashboards for small factories. Thirty people, started in 2019.", "Software", "Kochi"},
            {"Second Shift Robotics", "Robot arms for packing lines in food factories.", "Manufacturing", "Pune"},
            {"Kathal Foods", "Ready-to-cook jackfruit and millet meals, sold in 400 shops across Uttar Pradesh.", "Food", "Lucknow"},
            {"Blue Ledger Advisory", "Accounts, GST and compliance for startups.", "Finance", "Mumbai"},
            {"Neem and Brass", "Handmade brass kitchenware from Rajasthan's craftsmen, sold online.", "Retail", "Jaipur"},
            {"Malwa Agri Sensors", "Soil and water sensors for soybean and wheat farmers in Madhya Pradesh.", "Agritech", "Indore"},
        };
        for (Object[] b : list) {
            entries.save(by(entry("businesses", (String) b[0], (String) b[1], (String) b[2], (String) b[3]), someone()));
        }
        ToolEntry waiting = by(entry("businesses", "Lantern Learning", "Evening coding classes for school students in tier-two cities.", "Education", "Bhopal"), someone());
        waiting.setApproved(false);
        entries.save(waiting);
    }

    private void giveBack() {
        entries.save(by(entry("give-back", "A guest lecture on building for UPI", "Two hours, any Friday. I have worked on payments for nine years.", "Guest lecture", null), someone()));
        entries.save(by(entry("give-back", "Four summer internships in data science", "Two months at our Hyderabad office, with a stipend. Open to third-year students.", "Internships", null), someone()));
        entries.save(by(entry("give-back", "Mock interviews for the placement season", "Six alumni from product companies will take mock interviews on video in November.", "Placement help", null), someone()));
        entries.save(by(entry("give-back", "Old laptops for first-year students", "Our company is replacing forty laptops. They are three years old and work well.", "Equipment", null), someone()));
    }

    private void memoriam() {
        entries.save(entry("memoriam", "Gopalan Iyer", "A teacher of mathematics for forty years after he left the institute, and the first to arrive at every reunion of his batch. The batch has begun a book prize in his name.", "B.Tech 1978", null));
        entries.save(entry("memoriam", "Shirin Daruwala", "She built hospitals in three states and never missed a chapter meet in Mumbai. Remembered for her patience with young engineers.", "B.Tech 1984", null));
        entries.save(entry("memoriam", "Mohan Kelkar", "Researcher, trekker and a mentor to two generations of PhD students. His students will hold a lecture in his memory each August.", "PhD 1991", null));
    }

    /** Stories for the home page, newest first: title, text, kind, place, photograph. All of them are invented. */
    private static final String[][] STORIES = {
        {"Chennai alumni open a makers' lab for students", "The lab has 3D printers, a small workshop and mentors from the Chennai chapter at weekends. It is free for students of any college in the city.", "Give back", "Chennai", "iit_madras"},
        {"Three alumni startups raise their first round", "All three began with a grant from the alumni startup seed fund. Together they now employ 140 people.", "Startups", "Campus", "kahn_plaza"},
        {"Hyderabad chapter holds its first AI evening", "Two hundred alumni heard five short talks on building AI products in Indian languages. The next evening is in three months.", "Chapters", "Hyderabad", "osmania"},
        {"Indore gets its own alumni chapter", "Ninety alumni came to the first meet. The chapter will hold a startup evening every second month for founders from Madhya Pradesh.", "Chapters", "Indore", "iim_indore"},
        {"Pune alumni adopt a government school library", "The batch of 2008 gave 4,000 books in Marathi, Hindi and English, and will pay for a librarian for three years.", "Give back", "Pune", "pune_university"},
        {"Bengaluru alumni pay for a research fellowship", "The Bengaluru chapter raised \u20B960 lakh in six weeks. The first fellow will work on computing in Indian languages.", "Giving", "Bengaluru", "iisc"},
        {"New Delhi chapter starts a study circle for the civil services", "Alumni in public service meet aspirants every Sunday morning. Forty students came to the first one.", "Public service", "New Delhi", "jamia"},
        {"Mumbai lecture series enters its tenth year", "Every month an alumnus speaks to students on video from Mumbai. The hundredth talk was on building payment systems for a billion people.", "Chapters", "Mumbai", "mumbai_university"},
        {"Chennai reunion brings five batches together", "The batches of 2001 to 2005 met in Chennai for an evening of music by alumni bands, old and new.", "Reunions", "Chennai", "madras_senate"},
        {"Forty alumni return to teach for a week", "Engineers and founders spent a week teaching school students in Varanasi how to build their first app.", "Give back", "Varanasi", "bhu"},
        {"Delhi alumni mentor ninety first-generation students", "Each student from a family new to college gets one alumnus to call for a year: about courses, internships and the first job.", "Mentoring", "New Delhi", "library"},
        {"Class of 2001 celebrates its silver jubilee", "Two hundred batchmates and their families met for dinner in Mumbai before travelling to campus together.", "Reunions", "Mumbai", "rajabai"},
        {"The batch of 2016 plants its thousandth tree", "A promise made on convocation day: one tree for every student who has graduated since. The thousandth went into the ground this month.", "Batches", "Bengaluru", "iim_bangalore"},
        {"Jaipur chapter opens a coding club for schoolgirls", "Forty girls from government schools meet every Saturday. Twelve alumni take turns to teach.", "Give back", "Jaipur", "bits_pilani"},
        {"Kolkata alumni meet crosses three hundred", "The winter lunch by the river was the biggest the chapter has held. Seven batches from the 1980s came.", "Chapters", "Kolkata", "jadavpur"},
        {"Delhi alumni help write a digital skills plan", "Six alumni in government and industry worked on a plan to teach coding in 5,000 schools.", "Public service", "New Delhi", "iit_delhi"},
        {"Punjab alumni fund twenty scholarships", "The batch of 1999 raised the money in Amritsar in one evening.", "Giving", "Amritsar", "caps"},
        {"Kochi chapter starts a tourism tech meet", "Founders building for travel and houseboats in Kerala now meet every quarter.", "Startups", "Kochi", "iim_bangalore"},
        {"Mysuru reunion: four batches, one weekend", "The batches of 1990 to 1993 met in Mysuru and visited the palace at dusk.", "Reunions", "Mysuru", "iit_kanpur"},
        {"Indore founders' evening on campus", "Sixty founders from Indore and Bhopal met investors from the alumni startup seed fund.", "Startups", "Indore", "iim_indore"},
    };

    /** The stories are dated a few days apart, the first one this morning, so the news reads as a running record. */
    private void milestones() {
        for (int i = 0; i < STORIES.length; i++) {
            String[] row = STORIES[i];
            if (entries.existsByToolAndTitle("milestones", row[0])) {
                continue;
            }
            ToolEntry e = entry("milestones", row[0], row[1], row[2], row[3]);
            e.setPhoto(row[4]);
            e.setCreatedAt(LocalDateTime.now().minusDays(i * 3L).minusHours(1 + (i * 5) % 9));
            entries.save(e);
        }
    }

    private void missing() {
        Object[][] list = {
            {"Ramesh Tandon", "The post we sent came back in 2019. He worked with a public sector steel company.", "B.Tech 1982", "Bhilai"},
            {"Lata Venkataraghavan", "Last heard of teaching at a college in Tamil Nadu.", "M.Tech 1994", "Tiruchirappalli"},
            {"Pradeep Solanki", "His email address stopped working in 2021. He ran a transport business.", "B.Tech 1989", "Rajkot"},
            {"Nandita Barua", "Moved abroad around 2010. The batch has no phone number for her.", "B.Tech 2003", "Guwahati"},
            {"Yusuf Lakdawala", "The batch is planning its ruby reunion and would like to invite him.", "B.Tech 1986", "Surat"},
        };
        for (int i = 0; i < list.length; i++) {
            ToolEntry e = entry("missing", (String) list[i][0], (String) list[i][1], (String) list[i][2], (String) list[i][3]);
            if (i == 0) {
                reply(e, "I met him at a wedding in Raipur last year. I have his son's phone number and can pass it to the office.");
            }
            entries.save(e);
        }
    }

    private void papers() {
        entries.save(entry("documents", "Rules of the alumni association", "Who can be a member, how the committee is elected and how money is spent. Ask the office for a copy.", "Rules", null));
        entries.save(entry("documents", "Annual report", "What the association did in the year, with the audited accounts at the back.", "Report", null));
        entries.save(entry("documents", "Chapter handbook", "How to start a chapter, hold a meet and use the chapter grant.", "Handbook", null));
        entries.save(entry("documents", "Reunion planning checklist", "A week-by-week list for batch volunteers, from booking the hostel to the batch photograph.", "Checklist", null));
        entries.save(entry("resources", "Degree and transcript verification", "Employers and universities can ask the office to verify your degree. It takes five working days.", "Service", null));
        entries.save(entry("resources", "Library access for alumni", "Alumni may read in the library on any working day. Show your alumni card at the desk.", "Campus", null));
        entries.save(entry("resources", "Guest house booking", "Rooms on campus for alumni and their families, at member rates.", "Campus", null));
        entries.save(entry("resources", "Help for alumni founders", "The incubator gives alumni startups a desk, legal help and introductions to investors for the first year.", "Startups", null));
    }

    private void guidelines() {
        entries.save(entry("guidelines", "Use your own name", "Every member here has been checked by the alumni office. Write as yourself.", null, null));
        entries.save(entry("guidelines", "Keep other people's details private", "Do not copy a phone number or address out of the directory into a chat or a message to someone outside.", null, null));
        entries.save(entry("guidelines", "No selling in chats", "List your business under Alumni businesses and post jobs under Jobs. Chats are for talking.", null, null));
        entries.save(entry("guidelines", "Be kind", "Disagree with the idea, not the person. This matters most in Ask the alumni and In memoriam.", null, null));
        entries.save(entry("guidelines", "Report, do not argue", "If something looks wrong, write to the alumni office. The office can remove a post and it is noted in the activity log.", null, null));
    }
}
