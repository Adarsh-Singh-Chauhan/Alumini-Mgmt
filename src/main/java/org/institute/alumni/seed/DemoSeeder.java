package org.institute.alumni.seed;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import org.institute.alumni.config.AppProperties;
import org.institute.alumni.domain.*;
import org.institute.alumni.repository.*;
import org.institute.alumni.service.Slugs;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Fills an empty database on first start: everything the home page shows, plus
 * about 300 invented alumni so the directory and chapters feel lived in.
 * Every person here is made up.
 */
@Component
@Order(1)
public class DemoSeeder implements CommandLineRunner {

    private final ProgrammeRepository programmes;
    private final BatchRepository batches;
    private final AlumnusRepository alumni;
    private final ChapterRepository chapters;
    private final ChapterMeetRepository meets;
    private final ReunionRepository reunions;
    private final ClassNoteRepository notes;
    private final PersonOnTheMoveRepository people;
    private final MagazineIssueRepository issues;
    private final FundRepository funds;
    private final JobRepository jobs;
    private final MentorProfileRepository mentors;
    private final UserAccountRepository accounts;
    private final SiteFigureRepository figures;
    private final PasswordEncoder encoder;
    private final AppProperties props;

    private final Random random = new Random(1961);
    private final Map<String, Programme> programmeByCode = new HashMap<>();
    private final Map<Integer, Batch> batchByYear = new HashMap<>();
    private final Map<String, Chapter> chapterBySlug = new HashMap<>();
    private final Map<String, String> chapterForCity = new HashMap<>();
    private final Set<String> usedNames = new HashSet<>();
    private final List<Alumnus> everyone = new ArrayList<>();

    public DemoSeeder(ProgrammeRepository programmes, BatchRepository batches, AlumnusRepository alumni,
            ChapterRepository chapters, ChapterMeetRepository meets, ReunionRepository reunions, ClassNoteRepository notes,
            PersonOnTheMoveRepository people, MagazineIssueRepository issues, FundRepository funds, JobRepository jobs,
            MentorProfileRepository mentors, UserAccountRepository accounts, SiteFigureRepository figures,
            PasswordEncoder encoder, AppProperties props) {
        this.programmes = programmes;
        this.batches = batches;
        this.alumni = alumni;
        this.chapters = chapters;
        this.meets = meets;
        this.reunions = reunions;
        this.notes = notes;
        this.people = people;
        this.issues = issues;
        this.funds = funds;
        this.jobs = jobs;
        this.mentors = mentors;
        this.accounts = accounts;
        this.figures = figures;
        this.encoder = encoder;
        this.props = props;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (programmes.count() > 0) {
            return;
        }
        // The design's dates are in January and February; use the coming winter.
        LocalDate today = LocalDate.now();
        int winter = today.getMonthValue() >= 3 ? today.getYear() + 1 : today.getYear();

        seedFigures();
        seedProgrammesAndBatches();
        seedChapters();
        seedAlumni();
        seedConvenorsAndMeets(winter);
        seedReunions(winter);
        seedClassNotes();
        seedMagazineAndPeople(winter);
        seedFunds();
        seedJobsAndMentors();
        seedAccounts();
    }

    // ---------------------------------------------------------------- figures

    private void seedFigures() {
        figure("alumni", 41_300, "alumni in India and abroad", 1);
        figure("countries", 61, "countries", 2);
        figure("chapters", 20, "chapters, six of them abroad", 3);
        figure("magazine", 3, "issues of the alumni magazine a year", 4);
    }

    private void figure(String key, long amount, String label, int order) {
        SiteFigure f = new SiteFigure();
        f.setFigKey(key);
        f.setAmount(amount);
        f.setLabel(label);
        f.setSortOrder(order);
        figures.save(f);
    }

    // ------------------------------------------------- programmes and batches

    private void seedProgrammesAndBatches() {
        programme("B.Tech", "Bachelor of Technology");
        programme("MBA", "Master of Business Administration");
        programme("M.Tech", "Master of Technology");
        programme("PhD", "Doctor of Philosophy");
        for (int year = 1976; year <= 2024; year++) {
            Batch b = new Batch();
            b.setYear(year);
            batchByYear.put(year, batches.save(b));
        }
    }

    private void programme(String code, String name) {
        Programme p = new Programme();
        p.setCode(code);
        p.setName(name);
        programmeByCode.put(code, programmes.save(p));
    }

    // --------------------------------------------------------------- chapters

    private void seedChapters() {
        chapter("Bengaluru", "Bengaluru", "India", false, "Asia/Kolkata", 1240,
                "The largest chapter, and the one most likely to turn a meet into a product review. Monthly meets move between Koramangala and Indiranagar.", "Bengaluru");
        chapter("Delhi NCR", "New Delhi", "India", false, "Asia/Kolkata", 980,
                "Covers Delhi, Gurugram and Noida. Meets alternate between the three so nobody has to cross the whole region twice in a row.", "New Delhi", "Gurugram", "Noida");
        chapter("Mumbai", "Mumbai", "India", false, "Asia/Kolkata", 870,
                "Runs a breakfast series for alumni in finance and a monsoon trek that has never once been cancelled for rain.", "Mumbai");
        chapter("Hyderabad", "Hyderabad", "India", false, "Asia/Kolkata", 610,
                "A young chapter by average batch year, with a strong showing from technology and pharma.", "Hyderabad");
        chapter("Pune", "Pune", "India", false, "Asia/Kolkata", 540,
                "Known for its Sunday morning meets and a standing invitation to alumni driving up from Mumbai.", "Pune");
        chapter("Chennai", "Chennai", "India", false, "Asia/Kolkata", 420,
                "Meets by the sea in Adyar and keeps the best record of attendance of any chapter.", "Chennai");
        chapter("Ahmedabad", "Ahmedabad", "India", false, "Asia/Kolkata", 380,
                "The home chapter. Hosts visiting batches during reunion season and looks after the old campus walks.", "Ahmedabad");
        chapter("Kolkata", "Kolkata", "India", false, "Asia/Kolkata", 310,
                "Adda first, agenda second. Hosts an annual lecture each December.", "Kolkata");
        chapter("Jaipur", "Jaipur", "India", false, "Asia/Kolkata", 140,
                "A small chapter that meets every quarter, usually over dinner in C-Scheme.", "Jaipur");
        chapter("Kochi", "Kochi", "India", false, "Asia/Kolkata", 130,
                "Brings together alumni from across Kerala, with one meet a year in Thiruvananthapuram.", "Kochi");
        chapter("Chandigarh", "Chandigarh", "India", false, "Asia/Kolkata", 120,
                "Serves the tricity and alumni in Punjab and Himachal who would rather not drive to Delhi.", "Chandigarh");
        chapter("Lucknow", "Lucknow", "India", false, "Asia/Kolkata", 95,
                "Started by six batchmates from the eighties; now four times that at every meet.", "Lucknow");
        chapter("Bhubaneswar", "Bhubaneswar", "India", false, "Asia/Kolkata", 80,
                "The newest chapter in the east, formed after a reunion table discovered how many of them had moved home.", "Bhubaneswar");
        chapter("Goa", "Panaji", "India", false, "Asia/Kolkata", 60,
                "Small in winter, large whenever a batch decides to hold its get-together on the coast.", "Panaji");
        chapter("Bay Area, USA", "Sunnyvale", "USA", true, "America/Los_Angeles", 760,
                "The largest chapter abroad. Runs a mentoring circle for alumni who have just moved to the United States.", "San Francisco", "Sunnyvale");
        chapter("Singapore", "Singapore", "Singapore", true, "Asia/Singapore", 310,
                "Hosts dinner on the first Friday of every month. Visitors passing through are always welcome.", "Singapore");
        chapter("Dubai, UAE", "Dubai", "UAE", true, "Asia/Dubai", 280,
                "Brings together alumni across the Emirates, with a family day each winter.", "Dubai");
        chapter("London, UK", "London", "UK", true, "Europe/London", 265,
                "Meets in the City after work, and at Lord's once a summer when tickets allow.", "London");
        chapter("Toronto, Canada", "Toronto", "Canada", true, "America/Toronto", 190,
                "A welcoming first stop for alumni arriving in Canada, with a winter meet that is sensibly held indoors.", "Toronto");
        chapter("Sydney, Australia", "Sydney", "Australia", true, "Australia/Sydney", 120,
                "Covers Sydney and, by long-standing arrangement, anyone visiting from Melbourne.", "Sydney");
    }

    private void chapter(String name, String city, String country, boolean abroad, String zone, int members, String about, String... cities) {
        Chapter c = new Chapter();
        c.setName(name);
        c.setSlug(Slugs.of(name.contains(",") ? name.substring(0, name.indexOf(',')) : name));
        c.setCity(city);
        c.setCountry(country);
        c.setAbroad(abroad);
        c.setTimeZone(zone);
        c.setMembers(members);
        c.setAbout(about);
        chapters.save(c);
        chapterBySlug.put(c.getSlug(), c);
        for (String place : cities) {
            chapterForCity.put(place, c.getSlug());
        }
    }

    // ----------------------------------------------------------------- alumni

    private static final String[][] FIRST_NAMES = {
        {"Aarav", "Rohan", "Neha", "Pooja", "Vikram", "Ankit", "Shruti", "Nidhi", "Manish", "Ritika"},
        {"Harpreet", "Gurleen", "Jasdeep", "Simran", "Manpreet", "Navjot", "Amrit", "Kirat"},
        {"Anirban", "Sohini", "Debjit", "Rituparna", "Sayan", "Madhurima", "Arnab", "Ishita"},
        {"Karthik", "Divya", "Senthil", "Lakshmi", "Arvind", "Vignesh", "Meenakshi", "Revathi"},
        {"Sai Kiran", "Swathi", "Praveen", "Harika", "Venkat", "Sravani", "Naveen", "Keerthi"},
        {"Anoop", "Nimisha", "Jithin", "Anjali", "Vishnu", "Parvathy", "Sreejith", "Sneha"},
        {"Chetan", "Rashmi", "Pavan", "Deepa", "Sudeep", "Kavya", "Girish", "Sahana"},
        {"Sagar", "Mrunal", "Omkar", "Sayali", "Tejas", "Ketaki", "Aniket", "Gauri"},
        {"Jigar", "Hetal", "Parth", "Krupa", "Chirag", "Bhumi", "Dhaval", "Riddhi"},
        {"Imran", "Sana", "Faisal", "Ayesha", "Zubair", "Nazia", "Irfan", "Rukhsar"},
        {"Joel", "Rhea", "Kevin", "Maria", "Ashwin", "Anita", "Nigel", "Sharon"},
        {"Bhaskar", "Rimi", "Pranjal", "Mhonbeni", "Banteilang", "Lalrin", "Tenzing", "Junali"},
        {"Biswajit", "Smruti", "Debasish", "Itishree", "Soumya", "Lipika"},
    };

    private static final String[][] SURNAMES = {
        {"Sharma", "Verma", "Gupta", "Agarwal", "Mishra", "Tiwari", "Saxena", "Chauhan", "Bhatia", "Mathur"},
        {"Sandhu", "Gill", "Dhillon", "Arora", "Sethi", "Bajwa", "Chawla", "Grewal"},
        {"Chatterjee", "Banerjee", "Mukherjee", "Sengupta", "Ghosh", "Bose", "Dasgupta", "Roy"},
        {"Subramanian", "Raman", "Venkatesan", "Natarajan", "Iyer", "Rajagopal", "Sundaram", "Murugan"},
        {"Reddy", "Rao", "Naidu", "Chowdary", "Varma", "Gollapudi", "Kondapalli", "Vemuri"},
        {"Nair", "Menon", "Pillai", "Kurup", "Warrier", "Panicker", "Thampi", "Unnithan"},
        {"Gowda", "Hegde", "Shetty", "Bhat", "Kamath", "Shenoy", "Prabhu", "Nayak"},
        {"Deshpande", "Joshi", "Kulkarni", "Patil", "Gokhale", "Phadke", "Sawant", "Jadhav"},
        {"Patel", "Shah", "Mehta", "Desai", "Parekh", "Vora", "Trivedi", "Dalal"},
        {"Siddiqui", "Ansari", "Shaikh", "Mirza", "Farooqui", "Hussain", "Rizvi", "Kazi"},
        {"D'Souza", "Fernandes", "Pinto", "Mathew", "Varghese", "Rodrigues", "Lobo", "Kurian"},
        {"Hazarika", "Baruah", "Sangma", "Lyngdoh", "Jamir", "Gogoi", "Borah", "Deka"},
        {"Mohanty", "Panda", "Sahoo", "Pattnaik", "Dash", "Behera"},
    };

    private static final String[] COMPANIES = {
        "Sahyadri Logistics", "Nilgiri Foods", "Kaveri Analytics", "Indus Renewables", "Deccan Health", "Malabar Shipping",
        "Aravalli Capital", "Teesta Hydro", "Konkan Retail", "Vindhya Steel", "Sundarban Agritech", "Periyar Software",
        "Narmada Infrastructure", "Coromandel Assurance", "Himadri Pharma", "Chenab Mobility", "Godavari Microfinance",
        "Lotus Lane Ventures", "Tamarind Tree Consulting", "Banyan Advisory", "Peepal Education", "Neem Street Media",
        "Saffron Route Travel", "Blue Kurinji Labs", "Marigold Consumer", "Copperpot Kitchens", "Kite and Thread Apparel",
        "Ragi Robotics", "Lumen Payments", "Monsoon Climate Capital",
    };

    private static final String[] ROLES = {
        "Senior software engineer", "Engineering manager", "Data scientist", "Founder", "Chief technology officer",
        "Machine learning engineer", "Product manager", "Cloud architect", "DevOps lead", "Security engineer",
        "Vice president, engineering", "Head of product", "Research scientist", "Mobile developer", "Design lead",
        "Principal engineer", "Director, data platforms", "Chief operating officer",
    };

    private static final String[] SENIOR_ROLES = {
        "Independent director", "Advisor and angel investor", "Retired; teaches a term each year", "Chairperson", "Trustee",
    };

    private static final String[] HOSTELS = {
        "Hostel 3", "Hostel 7", "Hostel 9", "Hostel 12", "Hostel 14", "Hostel 18", "Hostel 21", "Section A", "Section B", "Section C", "Section D",
    };

    /** City, country, relative weight. Six Indian cities carry most of the weight. */
    private static final Object[][] PLACES = {
        {"Bengaluru", "India", 44}, {"Mumbai", "India", 40}, {"New Delhi", "India", 20}, {"Gurugram", "India", 16},
        {"Hyderabad", "India", 26}, {"Pune", "India", 22}, {"Chennai", "India", 20}, {"Ahmedabad", "India", 8},
        {"Kolkata", "India", 8},
        {"San Francisco", "USA", 14}, {"Sunnyvale", "USA", 12}, {"New York", "USA", 8}, {"Seattle", "USA", 5},
        {"Singapore", "Singapore", 16}, {"Dubai", "UAE", 12}, {"London", "UK", 13}, {"Toronto", "Canada", 9},
        {"Sydney", "Australia", 7}, {"Berlin", "Germany", 4}, {"Amsterdam", "Netherlands", 3}, {"Tokyo", "Japan", 3},
        {"Hong Kong", "Hong Kong SAR", 3}, {"Nairobi", "Kenya", 2}, {"Zurich", "Switzerland", 2}, {"Doha", "Qatar", 2},
    };

    /** One alumnus in every chapter city first, so no chapter page is empty. */
    private static final String[][] CHAPTER_CITIES = {
        {"Jaipur", "India"}, {"Kochi", "India"}, {"Chandigarh", "India"}, {"Lucknow", "India"}, {"Bhubaneswar", "India"},
        {"Panaji", "India"}, {"Noida", "India"},
    };

    private void seedAlumni() {
        // The people the home page names, and the demo alumna.
        person("Meera Krishnan", "B.Tech", 2009, "Mumbai", "India", "Chief technology officer", "Sahyadri Logistics", true);
        person("Arjun Bedi", "B.Tech", 2014, "Singapore", "Singapore", "Head of engineering, Southeast Asia", "Lumen Payments", true);
        person("Farah Qureshi", "MBA", 2017, "London", "UK", "Founder", "Monsoon Climate Capital", true);
        person("Ananya Rao", "B.Tech", 2012, "Bengaluru", "India", "Product director", "Kaveri Analytics", true);

        int totalWeight = 0;
        for (Object[] place : PLACES) {
            totalWeight += (Integer) place[2];
        }
        for (int i = 0; i < 300; i++) {
            String city;
            String country;
            if (i < CHAPTER_CITIES.length * 2) {
                String[] place = CHAPTER_CITIES[i % CHAPTER_CITIES.length];
                city = place[0];
                country = place[1];
            } else {
                int pick = random.nextInt(totalWeight);
                int at = 0;
                while (pick >= (Integer) PLACES[at][2]) {
                    pick -= (Integer) PLACES[at][2];
                    at++;
                }
                city = (String) PLACES[at][0];
                country = (String) PLACES[at][1];
            }
            // Later batches were larger, so lean towards recent years.
            int year = 1976 + (int) Math.floor(49 * Math.sqrt(random.nextDouble()));
            year = Math.min(2024, year);
            String code = "B.Tech";
            int roll = random.nextInt(100);
            if (roll < 14 && year >= 2006) {
                code = "MBA";
            } else if (roll < 24 && year >= 2000) {
                code = "M.Tech";
            } else if (roll < 29) {
                code = "PhD";
            }
            String role;
            String company = COMPANIES[random.nextInt(COMPANIES.length)];
            if (year <= 1988) {
                role = SENIOR_ROLES[random.nextInt(SENIOR_ROLES.length)];
            } else if ("PhD".equals(code)) {
                role = random.nextBoolean() ? "Professor of computer science" : "Associate professor, data science";
                company = random.nextBoolean() ? "A central university" : "A technology institute";
            } else if (year >= 2021) {
                role = random.nextBoolean() ? "Software engineer" : "Data analyst";
            } else {
                role = ROLES[random.nextInt(ROLES.length)];
            }
            person(inventName(), code, year, city, country, role, company, random.nextInt(100) < 60);
        }
    }

    private String inventName() {
        while (true) {
            int region = random.nextInt(FIRST_NAMES.length);
            String name = FIRST_NAMES[region][random.nextInt(FIRST_NAMES[region].length)] + " "
                    + SURNAMES[region][random.nextInt(SURNAMES[region].length)];
            if (usedNames.add(name)) {
                return name;
            }
        }
    }

    private Alumnus person(String name, String programme, int year, String city, String country, String role,
            String company, boolean showEmail) {
        usedNames.add(name);
        Alumnus a = new Alumnus();
        a.setFullName(name);
        a.setProgramme(programmeByCode.get(programme));
        a.setBatch(batchByYear.get(year));
        a.setRollNumber(programme + "/" + year + "/" + String.format("%03d", 1 + random.nextInt(380)));
        a.setHostel(HOSTELS[random.nextInt(HOSTELS.length)]);
        a.setRoleTitle(role);
        a.setCompany(company);
        a.setCity(city);
        a.setCountry(country);
        a.setEmail(Slugs.of(name).replace('-', '.') + "@alumni.example");
        a.setShowEmail(showEmail);
        a.setShowPhone(false);
        a.setApproved(true);
        a.setBio(bioFor(year, city));
        a.setCreatedAt(LocalDateTime.now().minusDays(30 + random.nextInt(900)));
        String chapterSlug = chapterForCity.get(city);
        if (chapterSlug != null) {
            a.getChapters().add(chapterBySlug.get(chapterSlug));
        }
        alumni.save(a);
        everyone.add(a);
        return a;
    }

    private static final String[] BIOS = {
        "Happy to hear from batchmates passing through %s.",
        "Came to campus by overnight train with one trunk; left with a great many friends.",
        "Still has the case mat from the first week, unread.",
        "Glad to speak to students thinking about a similar path.",
        "In %s since the move, and usually free for a coffee on Saturdays.",
        "Organises the batch trek whenever enough people answer the message.",
    };

    private String bioFor(int year, String city) {
        return random.nextInt(100) < 55 ? String.format(BIOS[random.nextInt(BIOS.length)], city) : null;
    }

    // ------------------------------------------------------ convenors and meets

    private void seedConvenorsAndMeets(int winter) {
        for (Chapter c : chapterBySlug.values()) {
            everyone.stream().filter(a -> a.getChapters().contains(c)).findFirst().ifPresent(c::setConvenor);
            chapters.save(c);
        }
        // Dates and neighbourhoods as on the home page.
        meet("bengaluru", winter, 1, 10, 11, 0, "Koramangala", "Sunday brunch. Families welcome; the chapter covers coffee.");
        meet("delhi-ncr", winter, 1, 17, 11, 30, "Gurugram", "Winter lunch on the lawns. Bring a batchmate who has not been before.");
        meet("mumbai", winter, 1, 24, 9, 0, "Powai", "Breakfast by the lake, then a short walk for those who want one.");
        meet("hyderabad", winter, 1, 11, 19, 0, "Gachibowli", "An evening for alumni in technology, with two short talks.");
        meet("pune", winter, 1, 31, 10, 30, "Baner", "Sunday morning meet. Visitors from Mumbai are expected and welcome.");
        meet("chennai", winter, 2, 7, 17, 30, "Adyar", "Tea by the sea, and planning for the summer lecture.");
        meet("bay-area", winter, 1, 18, 18, 30, "Sunnyvale", "Potluck dinner. New arrivals in the Bay Area eat free.");
        meet("singapore", winter, 1, 9, 19, 30, "Boat Quay", "The first dinner of the year, by the river.");
        meet("dubai", winter, 1, 23, 17, 0, "Jumeirah", "Family day on the beach, with cricket if the tide allows.");
        meet("london", winter, 1, 16, 18, 30, "the City", "After-work drinks, a short walk from Bank station.");
        meet("toronto", winter, 1, 30, 13, 0, "Downtown", "Winter lunch, indoors, with a welcome for the newest arrivals.");
        meet("sydney", winter, 2, 6, 16, 0, "Parramatta", "Afternoon barbecue in the park.");
        meet("ahmedabad", winter, 1, 22, 18, 0, "the old campus", "Hosting the silver jubilee batch for chai on the plaza steps.");
        meet("kolkata", winter, 2, 14, 17, 0, "Ballygunge", "Adda and tea; the agenda can wait.");
        meet("jaipur", winter, 2, 20, 19, 30, "C-Scheme", "Quarterly dinner.");
        meet("kochi", winter, 2, 13, 18, 0, "Fort Kochi", "Sunset meet near the waterfront.");
        meet("chandigarh", winter, 2, 21, 12, 30, "Sector 17", "Sunday lunch for the tricity.");
        meet("lucknow", winter, 2, 27, 19, 0, "Hazratganj", "Dinner, as always, with far too much food.");
        meet("bhubaneswar", winter, 2, 28, 11, 0, "Saheed Nagar", "The chapter's first annual meet.");
        meet("goa", winter, 2, 6, 17, 30, "Miramar", "Evening on the beach with visiting batchmates.");
    }

    private void meet(String slug, int year, int month, int day, int hour, int minute, String venue, String details) {
        ChapterMeet m = new ChapterMeet();
        m.setChapter(chapterBySlug.get(slug));
        m.setStartsAt(LocalDateTime.of(year, month, day, hour, minute));
        m.setVenue(venue);
        m.setDetails(details);
        meets.save(m);
    }

    // --------------------------------------------------------------- reunions

    private void seedReunions(int winter) {
        String jubileeSchedule = """
                Friday evening: arrivals, hostel rooms open from four o'clock
                Saturday morning: walk through the old campus with the archives team
                Saturday afternoon: the batch photograph on the plaza steps
                Saturday night: dinner on the lawn, with the mess playlist from your years
                Sunday morning: breakfast with faculty, then farewells by noon
                """;
        reunion("Class of 2001, silver jubilee", "25 years", 2001, LocalDate.of(winter, 1, 23), LocalDate.of(winter, 1, 24),
                "23 and 24 January", "Old campus", "kahn_lawn",
                "Twenty-five years after placement week, the Class of 2001 comes back to the plaza. Partners and children are welcome, and the hostel has kept a block of rooms for those who would like to stay on campus one more time.",
                jubileeSchedule);
        reunion("Class of 1986, ruby reunion", "40 years", 1986, LocalDate.of(winter, 1, 30), LocalDate.of(winter, 1, 31),
                "30 and 31 January", "Old campus", "conv2",
                "Forty years on. The batch that met in Goa last November has kept its promise to meet on campus next. The programme is unhurried on purpose: long meals, a short walk, and plenty of time to sit.",
                jubileeSchedule);
        reunion("Class of 2021, first reunion", "5 years", 2021, LocalDate.of(winter, 2, 13), null,
                "13 February", "Mumbai", "caps",
                "Five years out, and the first proper get-together for a batch that spent much of its time on campus behind screens. One evening in Mumbai, hosted with the chapter.",
                """
                Half past six: doors open
                Seven: a few words from the batch representatives
                Half past seven: dinner, and the convocation photographs nobody has seen yet
                """);
        reunion("Class of 2000, silver jubilee", "25 years", 2000, LocalDate.of(winter - 1, 1, 24), LocalDate.of(winter - 1, 1, 25),
                "24 and 25 January", "Old campus", "kahn_night",
                "One hundred and sixty-two of the batch came back, eleven of them from abroad. The batch gift went to the library's reading room.", null);
        reunion("Class of 1975, golden reunion", "50 years", 1975, LocalDate.of(winter - 1, 12, 13).minusYears(1), null,
                "13 December", "Old campus", "faculty_block",
                "Fifty years on, thirty-one members of the batch planted a neem by the faculty block and stayed for lunch with the first-year students.", null);
        reunion("Class of 2015, ten years on", "10 years", 2015, LocalDate.of(winter - 1, 2, 15), null,
                "15 February", "Bengaluru", "caps",
                "An evening in Indiranagar with the Bengaluru chapter. The batch set up a small fund for student emergencies that night.", null);
    }

    private void reunion(String title, String years, int batchYear, LocalDate start, LocalDate end, String dateLabel,
            String place, String photo, String description, String schedule) {
        Reunion r = new Reunion();
        r.setTitle(title);
        r.setSlug(Slugs.of(title));
        r.setYearsLabel(years);
        r.setBatchYear(batchYear);
        r.setStartDate(start);
        r.setEndDate(end);
        r.setDateLabel(dateLabel);
        r.setPlace(place);
        r.setPhoto(photo);
        r.setDescription(description);
        r.setSchedule(schedule);
        reunions.save(r);
    }

    // ------------------------------------------------------------ class notes

    private void seedClassNotes() {
        note(1986, "Forty of us met in Goa in November, forty years after our last placement day. Next time, on campus.", true);
        note(1999, "The batch group finally has a rival: a batch page where every address is up to date.", true);
        note(2014, "The Singapore lot hosts dinner on the first Friday of every month. Visitors are welcome.", true);
        note(1978, "Six of us still write letters. Real ones, with stamps. The rest of the batch may join at any time.", false);
        note(1986, "A reminder that the ruby reunion needs your photographs from the 1985 monsoon trek. Slides are fine; we have found a projector.", false);
        note(1992, "Our batch scholarship has now seen eleven students through the programme. Two of them came to the last get-together.", false);
        note(1999, "Congratulations to the three batchmates who became grandparents this year, which the rest of us refuse to believe.", false);
        note(2003, "The Delhi group met for the winter lunch in Gurugram. Twenty-two of us, and nobody talked about work until dessert.", false);
        note(2007, "The batch cricket team lost to the Class of 2009 again. A rematch is planned and a coach is being discussed.", false);
        note(2009, "Ten of us ran the Mumbai half marathon together. All ten finished, at ten quite different times.", false);
        note(2012, "The Bengaluru meet has moved to Sunday mornings so that those with small children can come. Attendance has doubled.", false);
        note(2014, "Wedding season: four in the batch this winter. The batch page has the dates for anyone who wants to travel.", false);
        note(2017, "The MBA class held its first reunion on a video call across nine time zones. London stayed up; Sydney got up early.", false);
        note(2019, "Five years out, a third of us have changed cities. Please update your address so the batch map stays honest.", false);
        note(2021, "Our first reunion is in Mumbai in February. Most of us have met more often online than in person; time to fix that.", false);
        note(2023, "First jobs, first appraisals. The batch group has opinions on both.", false);
    }

    private void note(int year, String text, boolean featured) {
        ClassNote n = new ClassNote();
        n.setBatch(batchByYear.get(year));
        n.setAuthor(everyone.stream().filter(a -> a.getBatch().getYear() == year).findFirst().orElse(null));
        n.setText(text);
        n.setApproved(true);
        n.setFeatured(featured);
        n.setCreatedAt(LocalDateTime.now().minusDays(random.nextInt(120)));
        notes.save(n);
    }

    // ---------------------------------------------------- magazine and people

    private void seedMagazineAndPeople(int winter) {
        MagazineIssue latest = issue("The winter issue", "Winter " + (winter - 1), LocalDate.of(winter - 1, 12, 1), "kahn_plaza",
                "The plaza is the centrefold this time: sixty years of photographs taken from the same step.", """
                Sixty winters on the plaza | The same view, photographed by eleven batches.
                The scholarship that pays itself forward | How the Class of 1996 built an endowment one small gift at a time.
                A dorm room, 1984 | What one alumna found in a trunk she had not opened in forty years.
                Chapters abroad | Notes from Singapore, Dubai and the Bay Area.
                The reading list | Six books the faculty want you to argue with.
                """);
        issue("The monsoon issue", "Monsoon " + (winter - 1), LocalDate.of(winter - 1, 8, 1), "kahn_lawn",
                "Rain on brick, and the batches that remember the year the lawn flooded.", """
                The year the lawn flooded | An oral history of the 1998 monsoon.
                Second careers | Four alumni who started again after fifty.
                From the archives | The first placement brochure, typed on a borrowed machine.
                Letters | Readers on the mess, mostly fondly.
                """);
        issue("The summer issue", "Summer " + (winter - 1), LocalDate.of(winter - 1, 4, 1), "caps",
                "Convocation, and what the newest alumni plan to do with their first year out.", """
                Caps in the air | Convocation in photographs.
                First year out | Twelve graduates on what surprised them.
                The long view | A PhD alumnus on thirty years of teaching.
                Giving, explained | Where last year's gifts went, in one page.
                """);
        issue("The winter issue", "Winter " + (winter - 2), LocalDate.of(winter - 2, 12, 1), "conv2",
                "Reunion season, with a guide to finding your old dorm after the renovations.", """
                Finding your dorm | A map for those returning after the renovations.
                Golden batch | The Class of 1975 on fifty years of friendship.
                The mess, reviewed | By people who ate there for two years and survived.
                """);
        issue("The monsoon issue", "Monsoon " + (winter - 2), LocalDate.of(winter - 2, 8, 1), "dorms",
                "Agriculture, water and the alumni working on both.", """
                Water work | Alumni in irrigation, from Vidarbha to the Nile.
                The M.Tech class at twenty-five | A programme that began with eighteen students.
                Chapter notes | Pune's Sunday mornings.
                """);
        issue("The summer issue", "Summer " + (winter - 2), LocalDate.of(winter - 2, 4, 1), "library",
                "The founding architects' drawings, shown in full for the first time.", """
                Drawn by hand | The original plans for the plaza.
                What we owe the library | An argument for quiet rooms.
                In memoriam | Remembering those the community lost this year.
                """);

        LocalDate recent = LocalDate.of(winter - 1, 12, 1);
        mover("Meera Krishnan", "B.Tech", 2009, "is the new chief technology officer of a logistics company in Mumbai.", recent, latest);
        mover("Arjun Bedi", "B.Tech", 2014, "has moved to Singapore to lead engineering for a payments company.", recent, latest);
        mover("Farah Qureshi", "MBA", 2017, "has started a climate technology fund in London.", recent, latest);
        LocalDate earlier = LocalDate.of(winter - 1, 8, 1);
        for (int i = 0; i < 6; i++) {
            Alumnus a = everyone.get(10 + i * 37);
            String news = switch (i) {
                case 0 -> "has joined the board of a rural health network as an independent director.";
                case 1 -> "has moved to " + a.getCity() + " to set up a new office for " + a.getCompany() + ".";
                case 2 -> "has published a first book, on building software for Indian languages.";
                case 3 -> "has been named " + a.getRoleTitle().toLowerCase(Locale.ENGLISH) + " at " + a.getCompany() + ".";
                case 4 -> "has left a software job after fourteen years to teach full time.";
                default -> "has raised a first round for a company that makes cold storage for vegetable markets.";
            };
            PersonOnTheMove p = mover(a.getFullName(), a.getProgramme().getCode(), a.getBatch().getYear(), news, earlier, null);
            p.setAlumnus(a);
            people.save(p);
        }
    }

    private MagazineIssue issue(String title, String season, LocalDate published, String photo, String editorNote, String contents) {
        MagazineIssue i = new MagazineIssue();
        i.setTitle(title);
        i.setSeason(season);
        i.setSlug(Slugs.of(season));
        i.setPublishedOn(published);
        i.setPhoto(photo);
        i.setEditorNote(editorNote);
        i.setContents(contents);
        return issues.save(i);
    }

    private PersonOnTheMove mover(String name, String programme, int year, String news, LocalDate posted, MagazineIssue issue) {
        PersonOnTheMove p = new PersonOnTheMove();
        p.setName(name);
        p.setProgrammeCode(programme);
        p.setBatchYear(year);
        p.setNews(news);
        p.setPostedOn(posted);
        p.setIssue(issue);
        p.setPublished(true);
        p.setAlumnus(alumni.findFirstByFullName(name).orElse(null));
        return people.save(p);
    }

    // ------------------------------------------------------------------ funds

    private void seedFunds() {
        fund("The alumni startup seed fund", "Startup fund \u00B7 Alumni founders",
                "Seed money for twenty student startups every year.",
                "Alumni founders and investors pay into this fund. Each year a panel of alumni picks twenty student teams and gives each up to \u20B95 lakh, a mentor from the same field and a desk in the campus incubator. Students of every branch can apply.",
                6_00_00_000L, 4_20_00_000L, 264, true, "Seventy per cent of this year's goal has come in.");
        fund("The Class of 1996 scholarship fund", "Scholarships \u00B7 Class of 1996",
                "Ten full scholarships a year, for students who cannot pay the fees.",
                "The Class of 1996 began this fund at its silver jubilee. The money is kept invested and never spent: each year's income pays the full fees of ten students whose families could not otherwise afford the course. Gifts of every size are added to it.",
                5_00_00_000L, 3_30_00_000L, 148, false, "Two-thirds of the way to this year's goal.");
        fund("The student emergency fund", "Annual fund \u00B7 Student welfare",
                "A train ticket home, a hospital bill, a laptop that died in exam week.",
                "Small grants, decided within two days by the dean of students, for costs no student plans for. Started by the Class of 2015 on the night of its ten-year reunion.",
                40_00_000L, 31_20_000L, 389, false, "More than three-quarters raised.");
        fund("The computing lab and library fund", "Annual fund \u00B7 Labs and library",
                "New machines for the computing lab, and a library that stays open late.",
                "Pays for GPU servers that every student can book, new books and journals, and longer reading-room hours during exams.",
                1_20_00_000L, 46_50_000L, 212, false, "A little over a third of the way there.");
        fund("The Class of 1988 faculty chair", "Endowment \u00B7 Class of 1988",
                "One professorship in artificial intelligence for public services.",
                "Pays for a professor whose research helps public services in India: health, farming, courts and computing in Indian languages. The first holder will be named when the fund reaches its goal.",
                8_00_00_000L, 2_10_00_000L, 61, false, "A quarter of the way, with the batch matching every gift.");
    }

    private void fund(String name, String label, String statement, String description, long goal, long raised, int donors,
            boolean featured, String progressLine) {
        Fund f = new Fund();
        f.setName(name);
        f.setSlug(Slugs.of(name.replace("The ", "")));
        f.setLabel(label);
        f.setStatement(statement);
        f.setDescription(description);
        f.setGoalRupees(goal);
        f.setRaisedRupees(raised);
        f.setDonors(donors);
        f.setFeatured(featured);
        f.setProgressLine(progressLine);
        funds.save(f);
    }

    // ------------------------------------------------------- jobs and mentors

    private void seedJobsAndMentors() {
        String[][] roles = {
            {"Software engineer, backend (Java)", "Software engineering", "Full time", "Build payment APIs used by two lakh shops. Two to four years of Java and Spring Boot."},
            {"Frontend engineer (React)", "Software engineering", "Full time", "Own the web app that farmers and traders use every morning. Good eye for detail needed."},
            {"Data scientist", "Data and AI", "Full time", "Forecast demand for a grocery delivery company working in thirty Indian cities."},
            {"Machine learning engineer, Indian languages", "Data and AI", "Full time", "Train speech and text models for Hindi, Tamil, Bengali and Marathi."},
            {"DevOps engineer", "Cloud and DevOps", "Full time", "Run Kubernetes clusters and keep deployments boring. On-call one week in five."},
            {"Android developer", "Mobile", "Full time", "Build an app that must work on low-cost phones and slow networks."},
            {"Cybersecurity analyst", "Security", "Full time", "Watch, test and harden the systems of a bank. CEH or similar is welcome, not required."},
            {"Product manager, UPI payments", "Product", "Full time", "Lead the merchant payments product. Engineers who want to move to product are welcome."},
            {"Software engineering intern, six months", "Software engineering", "Internship", "For final-year B.Tech and M.Tech students. Stipend of \u20B940,000 a month, with a job offer for those who do well."},
            {"Embedded systems engineer", "Electronics", "Full time", "Write firmware for electric two-wheeler chargers. C and a liking for hardware."},
            {"Full stack developer", "Software engineering", "Full time", "First engineering hire at a five-person startup. You will build almost everything."},
            {"Test automation engineer", "Software engineering", "Full time", "Build the test suite for a hospital records system used in four states."},
            {"Data analyst", "Data and AI", "Full time", "Suits a recent graduate who is good with SQL and likes explaining numbers."},
            {"Technical co-founder, agritech startup", "Startups", "Full time", "An alumnus with a working pilot in Madhya Pradesh is looking for a co-founder who can build."},
        };
        for (int i = 0; i < roles.length; i++) {
            Alumnus poster = everyone.get(5 + i * 19);
            Job j = new Job();
            j.setTitle(roles[i][0]);
            j.setArea(roles[i][1]);
            j.setJobType(roles[i][2]);
            j.setDescription(roles[i][3]);
            j.setCompany(poster.getCompany());
            j.setCity(poster.getCity());
            j.setCountry(poster.getCountry());
            j.setPostedBy(poster);
            j.setPostedOn(LocalDate.now().minusDays(2 + i * 4L));
            jobs.save(j);
        }

        String[][] offers = {
            {"Software engineering", "Coding interviews; the first job at a product company; moving from a service company to a product company", "Two calls a month"},
            {"Data and AI", "Getting into machine learning; projects that count; a master's degree or a job first", "One call a month"},
            {"Starting up", "Finding a co-founder; the first ten customers; raising a seed round in India", "Evenings, India time"},
            {"Higher studies", "GATE, MS abroad and PhD applications; writing a statement of purpose", "Weekends"},
            {"Careers abroad", "Visas, the first job search in a new country, building a network from nothing", "One call a month"},
            {"Government and public sector", "PSU jobs through GATE, the civil services, and technology jobs in government", "By arrangement"},
            {"Product", "Moving from engineering to product management; working with designers", "During weekends"},
            {"Finance and consulting", "Moving from engineering to finance or consulting; whether an MBA is worth it", "Two calls a month"},
            {"Design", "Building a design portfolio; working with engineers; freelance or full time", "One call a month"},
        };
        for (int i = 0; i < 18; i++) {
            Alumnus a = everyone.get(8 + i * 15);
            String[] offer = offers[i % offers.length];
            MentorProfile m = new MentorProfile();
            m.setAlumnus(a);
            m.setArea(offer[0]);
            m.setTopics(offer[1]);
            m.setAvailability(offer[2]);
            mentors.save(m);
        }
    }

    // --------------------------------------------------------------- accounts

    private void seedAccounts() {
        AppProperties.Demo demo = props.getDemo();

        UserAccount admin = new UserAccount();
        admin.setEmail(demo.getAdminEmail().toLowerCase(Locale.ENGLISH));
        admin.setPasswordHash(encoder.encode(PlatformSeeder.usable(demo.getAdminPassword(), "APP_DEMO_ADMIN_PASSWORD")));
        admin.setRole(Role.ADMIN);
        admin.setEnabled(true);
        accounts.save(admin);

        Alumnus ananya = alumni.findFirstByFullName("Ananya Rao").orElseThrow();
        ananya.setEmail(demo.getAlumnusEmail().toLowerCase(Locale.ENGLISH));
        ananya.setPhone("+91 55501 02012");
        ananya.setBio("Product director in Bengaluru. Organises the Sunday morning meets and keeps the Class of 2012 batch map honest.");
        alumni.save(ananya);

        UserAccount alumna = new UserAccount();
        alumna.setEmail(ananya.getEmail());
        alumna.setPasswordHash(encoder.encode(PlatformSeeder.usable(demo.getAlumnusPassword(), "APP_DEMO_ALUMNUS_PASSWORD")));
        alumna.setRole(Role.ALUMNUS);
        alumna.setEnabled(true);
        alumna.setAlumnus(ananya);
        accounts.save(alumna);

        // One registration and one class note waiting, so the admin desk has something on it.
        Alumnus waiting = new Alumnus();
        waiting.setFullName("Tanvi Kelkar");
        waiting.setProgramme(programmeByCode.get("B.Tech"));
        waiting.setBatch(batchByYear.get(2018));
        waiting.setRollNumber("PGP/2018/214");
        waiting.setEmail("tanvi.kelkar@alumni.example");
        waiting.setCity("Pune");
        waiting.setCountry("India");
        waiting.setApproved(false);
        alumni.save(waiting);
        UserAccount pending = new UserAccount();
        pending.setEmail(waiting.getEmail());
        pending.setPasswordHash(encoder.encode(java.util.UUID.randomUUID().toString()));
        pending.setRole(Role.ALUMNUS);
        pending.setEnabled(false);
        pending.setAlumnus(waiting);
        accounts.save(pending);

        ClassNote draft = new ClassNote();
        draft.setBatch(ananya.getBatch());
        draft.setAuthor(ananya);
        draft.setText("The Class of 2012 batch map now covers nineteen countries. If your pin is in the wrong city, tell us.");
        draft.setApproved(false);
        notes.save(draft);
    }
}
