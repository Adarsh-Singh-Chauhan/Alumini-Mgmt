package org.institute.alumni.config;

import java.util.List;
import org.springframework.stereotype.Component;

/**
 * What the helper in the corner of every page knows. The AI helper is given these as facts about the site;
 * without an AI key they are also the whole of what it can answer: a fixed list matched by keyword in the
 * browser: no outside service is called and nothing a visitor types is stored. To teach it something new,
 * add a line here.
 */
@Component("helper")
public class HelpDesk {

    /** One thing the helper knows: a short button label, the question, words that point to it, the answer and a link. */
    public record Topic(String chip, String question, String keys, String answer, String href, String linkText) {
        public String getChip() { return chip; }
        public String getQuestion() { return question; }
        public String getKeys() { return keys; }
        public String getAnswer() { return answer; }
        public String getHref() { return href; }
        public String getLinkText() { return linkText; }
    }

    private static final List<Topic> TOPICS = List.of(
        new Topic("Register", "How do I register?", "register join signup sign-up new account member roll judna",
            "Fill in one short form with your name, programme, batch year and roll number. The alumni office checks it, usually within a day, and then your sign-in opens.",
            "/register", "Open the registration form"),
        new Topic("Sign in", "How do I sign in?", "sign login log password email forgot",
            "Use the email and password you chose when you registered. If the office has not approved you yet, the sign-in page will tell you that it is still waiting.",
            "/login", "Go to sign in"),
        new Topic("Find a batchmate", "How do I find a batchmate?", "find search batchmate classmate friend directory people name city batch senior junior dost dhundo",
            "Open the directory and search by name, programme, batch year, city or country. Email and phone show only if that person has chosen to share them with signed-in alumni.",
            "/directory", "Open the directory"),
        new Topic("Reunions", "How do I reply to a reunion?", "reunion rsvp jubilee meet campus hostel room event events",
            "Open your batch's reunion, give your name, how many guests are coming and whether you need a hostel room. It takes about a minute and you do not need to sign in.",
            "/reunions", "See the reunions"),
        new Topic("Jobs", "Where are the jobs?", "job jobs work career hiring referral internship intern software developer engineer placement naukri",
            "Alumni post openings they are hiring for: software, data, product and startup roles, and internships for students. Each job shows who posted it, so you can ask them.",
            "/jobs", "See the jobs"),
        new Topic("Mentors", "How do I talk to a senior?", "mentor mentors mentorship senior guide guidance advice gate ms higher studies interview",
            "The mentors page lists alumni who give an hour to guide students and juniors on jobs, higher studies and startups. Open a mentor's profile to write to them.",
            "/mentors", "See the mentors"),
        new Topic("Startup fund", "How do I give, or get startup money?", "give giving donate donation fund funds startup seed money scholarship pledge pay payment paisa chanda",
            "Alumni give to funds such as the startup seed fund and scholarships. In this demo a pledge is only recorded: no money is taken. Students apply to the seed fund through the alumni office.",
            "/giving", "See the funds"),
        new Topic("Chapters", "Is there an alumni group in my city?", "chapter chapters city group meet meetup local delhi mumbai bengaluru pune hyderabad chennai indore abroad",
            "There are twenty chapters, fourteen in India and six abroad. Each chapter page shows its next meet in your own local time.",
            "/chapters", "Find your chapter"),
        new Topic("Alumni card", "Where is my alumni card?", "card id identity membership member number library guest house",
            "After you sign in, your alumni card shows your name, programme, batch and member number. You can print it.",
            "/tools/card", "Open the alumni card"),
        new Topic("Polls and elections", "How do I vote?", "vote poll polls election elections president treasurer voting",
            "Sign in, open Polls or Elections, choose one option and press Vote. Each member has one vote, and the site records that you voted, not what you chose.",
            "/tools/elections", "Open the elections"),
        new Topic("My details", "How do I change my details?", "change update edit details profile address phone privacy hide show account",
            "Sign in and open your account. You can change your city, job and contact details, and choose whether batchmates can see your email and phone.",
            "/account", "Open your account"),
        new Topic("All tools", "What else can I do here?", "tool tools feature features everything blood donor ledger chat ask business album photo document guideline",
            "There are thirty-five tools: chats, Ask the alumni, blood donors, alumni businesses, the expense ledger, photo albums and more, all on one page.",
            "/tools", "Open all tools"));

    public List<Topic> getTopics() {
        return TOPICS;
    }
}
