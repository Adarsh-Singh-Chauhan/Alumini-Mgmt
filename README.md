<p align="center">
  <img src="docs/banner.svg" alt="Alumni web app: Find your batchmates. Stay connected. 41,300 alumni, 61 countries, 20 chapters, 35 tools." width="100%">
</p>

<p align="center"><img src="docs/teambytes.png" alt="Team Bytes: build, solve, grow together" width="180"></p>

# Alumni web app

**Live demo:** [https://alumni-mgmt-demo.onrender.com](https://alumni-mgmt-demo.onrender.com)


Built by **Team Bytes**. The Team Bytes mark is the site's crest, browser icon and footer logo (`static/img/teambytes*.png`).

**One website for everyone who studied at an Indian institute.** Find a batchmate, reply to a reunion, post or find a software job, talk to a senior, back the student startup seed fund, vote in the association's election, and carry an alumni card. The alumni office approves members, reads posts before they appear, and keeps a public ledger. It runs on a laptop with one command, and it works the same on a phone.

It is a **demo**: the institute ("Your Institute of Technology", YIT), its alumni and the figures are invented. One settings file gives it a real institute's name.

| | |
|---|---|
| **Run** | `./mvnw spring-boot:run`, then open `http://localhost:8080` |
| **Stack** | Java 25, Spring Boot 4.2, Spring MVC, Thymeleaf, Spring Data JPA, Spring Security, H2 (PostgreSQL profile included) |
| **Front end** | Hand-written CSS and one plain JavaScript file. No framework, no build step |
| **Look** | Poppins, crimson `#C8102E`, rounded panels and pill buttons, photographs from all over India |
| **Size** | 35 tools, 304 invented alumni, 20 chapters, 6 reunions, 5 funds, 28 automated tests |

<p align="center">
  <img src="docs/home.jpg" alt="The home page: the headline 'Find your batchmates. Stay connected.' over a brick campus, a search bar, and a small live phone with a 'Try our phone app' button" width="100%">
</p>

## Contents

1. [The problem](#the-problem)
2. [Who it is for, and why it helps](#who-it-is-for-and-why-it-helps)
3. [What is in it](#what-is-in-it)
4. [The phone demo and the portfolios](#the-phone-demo-and-the-portfolios)
5. [Run it](#run-it)
6. [Demo sign-in](#demo-sign-in)
7. [How it is built](#how-it-is-built)
8. [How the main flows work](#how-the-main-flows-work)
9. [Design and motion](#design-and-motion)
10. [Make it yours](#make-it-yours)
11. [Tests and checks](#tests-and-checks)
12. [Security](#security)
13. [Before it is used for real](#before-it-is-used-for-real)
14. [Project map and credits](#project-map-and-credits)

## The problem

An institute's alumni are its longest relationship, and usually its worst-kept record.

- **Addresses go stale.** The office holds a spreadsheet; the real list lives in forty batch WhatsApp groups that the office cannot see.
- **Reunions run on phone calls.** Who is coming, with how many guests, and who needs a hostel room is collected by hand every year.
- **Jobs and advice are lost in chats.** A senior is hiring a backend engineer, a junior wants GATE or MS advice, and neither finds the other.
- **Money is opaque.** A batch raises funds for a scholarship or a student startup and nobody can see how far it got or where it was spent.
- **Too many apps.** Polls in one app, meetings in another, the blood donor list in a spreadsheet, the election on paper.

This project puts all of it on one site that the alumni office controls, in plain words, that works on any phone.

## Who it is for, and why it helps

| Who | What they get | Why it matters |
|---|---|---|
| **Alumni** | Directory search, reunion replies, jobs and referrals, mentors, Ask the alumni, batch and city chats, polls, elections, an alumni card | One place instead of forty groups; you choose what others see about you |
| **Students** | Computer science jobs and internships posted by alumni, mentors, the startup seed fund | A direct line to seniors who are hiring or can guide |
| **The alumni office** | One desk: approve members and posts, publish all at once, reports, a CSV export, an activity log, settings, the tool shelf | Every decision is recorded, nothing appears without the office |
| **Chapter and batch volunteers** | A page for each reunion and city chapter, meetings with minutes, the expense ledger | The phone calls and spreadsheets stop |
| **The institute** | Funds with visible progress, a public ledger, a demo of what a government-grade alumni platform can be | Trust: every rupee in and out is in the open |
| **A developer** | A small Spring Boot codebase with no front-end build, seed data, tests, and a rebrand in one file | Easy to read, change and host |

## What is in it

**35 tools in six groups**, all on `/tools`, all working:

| Group | Tools |
|---|---|
| Start here | Invite, Page (about the platform) |
| Everyday | Mentorship, Local issues, Blood donors |
| Money | Payments, Expense ledger, Fundraising |
| Together | Events, Polls, Meetups, Batch and city chats, Meetings, Elections, Jobs and referrals, Ask the alumni, Alumni businesses, Give back, In memoriam, Milestones, Photo albums |
| Records and help | Members, Batch directory, Missing batchmates, Alumni card, Documents, Resources, User guide, Features, Guidelines |
| Admin (office only) | Requests, Reports, Tool shelf, Activity log, Settings |

**Main pages**

| Page | Address | What it does |
|---|---|---|
| Home | `/` | Hero with search, a small live phone, "Please try our phone app", alumni news carousel, tools, batch news, reunions, city chapters, the startup seed fund, and the phone that scrolls with you |
| Phone demo | `/phone` | The whole site and two alumni portfolios playing inside a phone held in a hand, about 1 minute 45 seconds, with Pause and Start again |
| Directory | `/directory` | Filters by name, programme, year, city, country. Signed-out visitors see name, programme, year and city only |
| Chapters | `/chapters` | 14 Indian cities and 6 abroad; the next meet in the chapter's time and yours |
| Reunions | `/reunions` | Reply with attending, guests and a hostel room |
| Giving | `/giving` | The alumni startup seed fund and four more. A pledge is recorded; no money is taken |
| Jobs, Mentors | `/jobs`, `/mentors` | Software, data, product and startup roles and internships; seniors who give an hour |
| Guide | `/guide` | Short user guide and feature list inside the site |
| Admin | `/admin` | Requests, Reports, Tool shelf, Activity log, Settings |

**The helper.** A small robot in the corner of every page answers common questions (register, sign in, find a batchmate, reunions, jobs, mentors, startup fund, chapters, alumni card, voting, privacy, all tools) and links to the right page. It understands a few Hindi words too ("naukri", "dost", "paisa"). It is a fixed list in `config/HelpDesk.java`, not an AI, and nothing typed into it leaves the page.

<p align="center">
  <img src="docs/news.jpg" alt="Alumni news from across India: a black and white photo waits on the left, the main photo in colour, its story beside it with arrows, a progress line and Pause" width="49%">
  <img src="docs/helper.jpg" alt="The alumni helper open in the corner, answering a question about jobs with a link to the jobs page" width="49%">
</p>

## The phone demo and the portfolios

The phone is not a picture or a video. It is this site, loaded live in a frame 390 by 844 and drawn inside a phone held in a hand, so every button inside it works.

- **On the home page** (`#on-your-phone`) the stage stays still while you scroll: the phone rises, photographs from around India float past, a line lights up word by word, and the three steps (register, reunions, tools) play with the page scrolling inside the phone. A small robot says what you are looking at.
- **On `/phone`** the same sequence plays by itself, about 1 minute 45 seconds, with Pause, Start again and a clock. Moving your mouse onto the phone pauses it so you can use it.
- **Alumni portfolios.** The last two screens load the live portfolio websites of two alumni, Adarsh Singh Chauhan and Ansh Dubey (software development engineers). They are listed under `app.portfolios` in `application.yml`; add or remove lines there. Outside sites load in a sandboxed frame.
- **Inside the phone** a link, a form, a sign-in or a redirect keeps the phone layout (`embed=1` is carried through by `config/EmbedFilter.java` and the script).
- With reduced motion, or on a small screen, it is a plain phone with buttons (or, on a phone, a short list).

<p align="center">
  <img src="docs/phone-demo.jpg" alt="The phone demo page: the directory running inside a phone held by a drawn hand, India photographs around it, numbered screen buttons, Pause and Start again, and the clock at 0:24 of 1:46" width="49%">
  <img src="docs/phone-portfolio.jpg" alt="On a dark background, the phone in the hand shows the live portfolio site of Adarsh Singh Chauhan, with his name on the left" width="49%">
</p>
<p align="center">
  <img src="docs/mobile.jpg" alt="The home page on a phone: headline, buttons, the search bar, the tab bar with the round RSVP button, and the helper" width="26%">
</p>

## Run it

You need **JDK 25 or newer**. Nothing else: the Maven wrapper is in the repository, and the database is a file it creates itself.

```bash
# macOS, Linux, Git Bash
./mvnw spring-boot:run
```

```powershell
# Windows PowerShell or Command Prompt
.\mvnw.cmd spring-boot:run
```

If `java -version` shows an older Java, point `JAVA_HOME` at JDK 25 first (for example `$env:JAVA_HOME="C:\Users\<you>\.jdks\jdk-25"` in PowerShell).

Open **http://localhost:8080**. The first start fills the database with about 300 invented alumni, 20 chapters, reunions, funds, jobs and an entry or more in every tool.

To start again from clean demo data, stop the app and delete the `data/` folder.

## Demo sign-in

| Role | Email | Password |
|---|---|---|
| Alumni office (admin) | `admin@alumni.example` | `plaza-admin-2001` |
| Alumna (Ananya Rao, B.Tech 2012) | `ananya.rao@alumni.example` | `plaza-alumna-2012` |

These accounts are created on the first start only. They are demo values, kept in `application.yml`; before showing the site to anyone outside, set your own with the environment variables `APP_DEMO_ADMIN_PASSWORD` and `APP_DEMO_ALUMNUS_PASSWORD` (and delete `data/` so they are applied).

**Things to try**

1. Signed out: open `/tools/polls` and press **Sign in**. After signing in you come straight back to the poll. Vote once; the button goes away.
2. As the alumna: post in Local issues or Alumni businesses. It waits for the office.
3. As the admin: open `/admin/tools`, publish it, then see the line in `/admin/log`.
4. Open `/tools/card` for the alumni card, `/tools/expense-ledger` for the public ledger.
5. Register a new member, try to sign in (you are told to wait), approve yourself as the admin.
6. Open `/phone` and let it play.

## How it is built

```mermaid
flowchart LR
  B["Browser<br/>HTML, site.css, site.js"] --> F["EmbedFilter<br/>keeps the phone layout"]
  F --> S["Spring Security<br/>form login, CSRF, roles"]
  S --> W["web<br/>controllers and forms"]
  W --> V["service<br/>search, registration, replies, giving, reports"]
  V --> R["repository<br/>Spring Data JPA"]
  R --> D[("H2 file<br/>or PostgreSQL")]
  W --> T["Thymeleaf<br/>layout, fragments, pages"]
  C["config<br/>identity, tools, photos, helper"] --> T
  E["seed<br/>demo data on first start"] --> R
```

| Package | What lives there |
|---|---|
| `config` | Institute identity from `application.yml`, security rules, `ToolShelf` (the 35 tools), `HelpDesk` (the helper's answers), `EmbedFilter`, the photo library, formats |
| `web` | One controller per section, `ToolsController` for every board, `OfficeController` for the admin desk, form objects |
| `service` | Directory search, registration and approval, reunion replies, pledges, reports, the activity log |
| `domain` | JPA entities: `Alumnus`, `Chapter`, `Reunion`, `Rsvp`, `Fund`, `Pledge`, `Job`, `MentorProfile`, `ToolEntry`, `ToolVote`, `UserAccount` and more |
| `repository` | Spring Data interfaces |
| `seed` | The demo data, written once into an empty database |

Decisions worth knowing:

- **Server-rendered on purpose.** Every page is plain HTML from Thymeleaf and works with JavaScript off; the script adds motion, the menu, the carousel, the helper and the phone.
- **One engine for most tools.** A tool is one line in `ToolShelf`: its kind (board, thread, poll, ledger or link), whether the office alone posts, whether posts wait for approval, whether replies are private. One controller and one template serve all of them.
- **Identity is data.** Templates never spell the institute's name; they read `application.yml`.
- **Payments are behind an interface.** The stub returns a `DEMO-` reference; a real gateway (UPI, cards) is one new class.

## How the main flows work

**Joining.** A registration creates a hidden record and an account that cannot sign in. The office decides.

```mermaid
flowchart LR
  A["Fills in /register"] --> B["Saved, not yet approved"]
  B --> C{"Office reviews at /admin"}
  C -- Approve --> D["In the directory, can sign in"]
  C -- Turn away --> E["Record removed"]
  B -. "signs in early" .-> F["Told to wait"]
```

**Posting in a tool.** Moderated tools wait for the office; every decision is logged.

```mermaid
flowchart LR
  P["Member posts in a tool"] --> Q{"Moderated?"}
  Q -- No --> L["Appears at once"]
  Q -- Yes --> W["Waits at /admin/tools"]
  W -- Publish --> L
  W -- Remove --> X["Removed"]
  W --> G["Line in /admin/log"]
```

**Voting.** One vote per account per poll or election; the site records that you voted, not what you chose.

**Signing in from a tool.** "Sign in" on any board goes to `/tools/{key}/join`, which needs a sign-in, so you return to the same board afterwards. Inside the phone the same happens in the phone layout.

## Design and motion

- **Colour.** White paper, ink `#171614`, dark band `#17110E`, crimson accent `#C8102E`, soft tinted tiles for tools.
- **Type.** Poppins, bold for headings.
- **Shapes.** Rounded panels, pill buttons, a rounded search bar, a tab bar with a round central RSVP button on phones.
- **Photographs.** 23 photographs from all over India: Ahmedabad, Indore, Bengaluru, Mumbai, Varanasi, Jaipur, Kolkata, Amritsar, Kerala, New Delhi, Mysuru and Guwahati.
- **Motion.** The hero photo drifts and the headline rises line by line; a thin line shows how far down the page you are; figures count up; tiles and rows rise as they enter; the news carousel keeps moving, with photographs in black and white until they reach the main place, where they turn to colour; the phone scrolls with you; the robot blinks and nods. Only `transform` and `opacity` are animated, with one easing curve, and everything stops for anyone who asks for reduced motion.
- **On a phone.** Below 760px a tab bar holds Home, Directory, RSVP, Tools and More; the header's Menu opens a full-screen menu. Tap targets are at least 44px.

## Make it yours

**Rebrand.** Edit `src/main/resources/application.yml`:

```yaml
app:
  institute:
    name: Your Institute of Technology
    office: Alumni and External Relations
    short-name: YIT
    accent: "#C8102E"
    crest-text: Crest
  portfolios:
    - name: Adarsh Singh Chauhan
      role: Software Development Engineer
      url: https://adarsh-engineering-portfolio-rust.vercel.app/
```

Restart, and the header, footer, titles and the phone demo change. No template needs editing.

**Teach the helper.** Add a `Topic` line in `config/HelpDesk.java`: a button label, the question, keywords, the answer and a link.

**Add a tool.** Add a line in `config/ToolShelf.java` with its kind and rules; the shelf, the board, the forms and the office queue follow.

**Change the photographs.** Put `name.jpg` (about 1920px) and `name-sm.jpg` (about 960px) in `static/img`, add a line in `config/PhotoLibrary.java`, and update the credit line in `fragments/footer.html` and `CREDITS.md`.

**Use PostgreSQL.**

```bash
DATABASE_URL=jdbc:postgresql://localhost:5432/alumni DATABASE_USER=alumni DATABASE_PASSWORD=... \
  ./mvnw spring-boot:run -Dspring-boot.run.profiles=postgres
```

## Tests and checks

```bash
./mvnw test
```

28 tests, against a throwaway in-memory database seeded like the demo:

| Test | What it proves |
|---|---|
| `DirectorySearchTest` | Filters combine, results come 25 to a page in name order, company search is closed to signed-out visitors, waiting registrations stay out |
| `RegistrationApprovalTest` | A new member is hidden and cannot sign in until approved; turning one away removes the record |
| `RsvpTest` | A reply is saved with guests and a room, a second reply changes the first, a past reunion takes none |
| `ToolsTest` | Visitors see 30 tools (the 5 office tools stay hidden), office-only lists refuse alumni posts, "Sign in" brings you back, redirects inside the phone keep the phone layout, `/phone` plays by itself, the helper is on every page but not inside the phone |
| `WebSmokeTest` | Home content, no phone inside the phone, the admin desk asks visitors to sign in, CSRF is enforced, friendly 404 |

The site was also driven in a headless browser at 1360px and 390px: every tool tile opens; signed in as the alumna a post, a reply and a vote went through; as the admin a waiting post was published and logged; inside the phone, sign-in, vote and post kept the phone layout; no sideways scroll and no console errors.

## Security

- Passwords are BCrypt hashes; CSRF protection is on for every form; everything typed is escaped by Thymeleaf.
- `/admin/**` needs the admin role; posting, replying and voting need a signed-in member; office-only lists refuse anyone else (403).
- Members-only lists (chats, blood donors and others with contact details) are hidden from visitors.
- The CSV export guards against spreadsheet formula injection.
- The site can only be framed by itself; outside portfolio sites load in a sandboxed frame with no referrer.
- No real secrets are in the repository. The demo passwords above are placeholders with environment overrides.

## Before it is used for real

- Sending email (approval, replies) is not built; messages show on screen only.
- No payment is taken: a pledge is a record with a `DEMO-` reference. Connect a real gateway behind `PaymentGateway`.
- Documents and photo albums link to files; uploading is not built.
- The helper answers from a fixed list; it is not an AI.
- The page loads Poppins from Google Fonts, and the phone demo loads the two portfolio websites; both are outside requests.
- Host it behind HTTPS, set your own demo passwords or remove the demo accounts, and use the PostgreSQL profile.

## Project map and credits

```
src/main/java/org/institute/alumni/   config, web, service, domain, repository, seed
src/main/resources/templates/         layout, fragments (header, footer, reel, helper), pages, tools/, admin/, error/
src/main/resources/static/            css/site.css, js/site.js, img/
src/main/resources/application.yml    identity, portfolios, demo sign-ins, database, postgres profile
src/test/                             five test classes
docs/                                 the banner and screenshots used on this page
```

All people, companies and figures on the site are invented, except the two alumni portfolio websites shown at their owners' request. The photographs are from Wikimedia Commons and are used under their Creative Commons licences; authors and licences are in [CREDITS.md](CREDITS.md) and in the site footer.
