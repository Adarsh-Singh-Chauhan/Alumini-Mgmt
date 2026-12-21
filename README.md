<p align="center">
  <img src="docs/banner.svg" alt="Alumni web app: The plaza is waiting for you. 41,300 alumni, 61 countries, 20 chapters." width="100%">
</p>

# Alumni web app

A complete, working alumni site for an Indian institute: a directory, class notes, city chapters, reunions with replies, a magazine, giving with pledges, jobs, mentors, registration with office approval, and an admin desk. It is server-rendered with Java and Spring Boot, styled with hand-written CSS, and starts with one command.

It is a **sample**: the institute, the people and the figures are invented. Change one settings file and it carries a real institute's name.

| | |
|---|---|
| **Run** | `./mvnw spring-boot:run`, then open `http://localhost:8080` |
| **Stack** | Java 25, Spring Boot 4.2, Spring MVC, Thymeleaf, Spring Data JPA, Spring Security, H2 (PostgreSQL profile included) |
| **Front end** | Hand-written CSS and one small plain JavaScript file. No framework, no build step |
| **Typeface** | Times New Roman for headings and text, IBM Plex Sans Condensed for small labels |

<p align="center">
  <img src="docs/home.jpg" alt="The home page: a photograph of a brick campus plaza with the headline 'The plaza is waiting for you', three links on a glass strip, and four figures below" width="100%">
</p>

## Contents

1. [The problem](#the-problem)
2. [Who it is for, and what each gets](#who-it-is-for-and-what-each-gets)
3. [What is in it](#what-is-in-it)
4. [Run it](#run-it)
5. [Demo sign-in](#demo-sign-in)
6. [How it is built](#how-it-is-built)
7. [How the main flows work](#how-the-main-flows-work)
8. [Design and motion](#design-and-motion)
9. [Make it yours](#make-it-yours)
10. [Tests and checks](#tests-and-checks)
11. [Security](#security)
12. [Limits of the demo](#limits-of-the-demo)
13. [Project map and credits](#project-map-and-credits)

## The problem

An institute's alumni are its longest relationship, and usually its worst-kept record.

- **Addresses go stale.** The office holds a spreadsheet; the real list lives in forty batch chat groups that the office cannot see.
- **Reunions run on phone calls.** Who is coming, with how many guests, and who needs a hostel room is collected by hand, every year, by volunteers.
- **Giving is opaque.** A batch raises money for a scholarship and nobody can see how far it has got.
- **Alumni abroad are an afterthought.** Meet times are announced in Indian time, amounts only in rupees.
- **Off-the-shelf portals look like software.** They are built from cards, icons and stock pictures, and they do not feel like the place people remember.

This project answers those five things with one site that looks like the institute's own print, not like a dashboard.

## Who it is for, and what each gets

| Who | What they get |
|---|---|
| **Alumni** | Find a classmate by name, programme, year, city or country. Write a note for the batch. Reply to a reunion in a minute. See the local chapter's next meet in their own time zone. Choose what the directory shows about them. |
| **The alumni office** | One desk for everything that waits on them: registrations to approve, class notes to read, and counts of replies and pledges. Reunions, chapters, funds, magazine issues and the home page figures are edited in forms, not in code. |
| **Batch and chapter volunteers** | A page for each reunion and each chapter, with the list of who has replied, so the phone calls stop. |
| **The institute and its students** | Funds with visible progress, a jobs list posted by alumni, and mentors who have said how they will help. |
| **A developer or an agency** | A small, readable Spring Boot codebase with no front-end build, seed data, tests, and a rebrand that takes one file. |

## What is in it

| Page | Address | What it does |
|---|---|---|
| Home | `/` | Hero, four figures from the database, class notes, people on the move, reunions, chapters, the featured fund, and a live phone preview |
| Directory | `/directory` | Filters kept in the address, 25 to a page. Signed-out visitors see name, programme, year and city only |
| Profile | `/alumni/{id}` | A member's record. Email and phone appear only if the member allows it, and only to signed-in alumni |
| Class notes | `/class-notes` | Notes by batch. Signed-in alumni write; the office approves before a note appears |
| Chapters | `/chapters`, `/chapters/{slug}` | Twenty chapters. The next meet is shown in the chapter's time and the visitor's own |
| Reunions | `/reunions`, `/reunions/{slug}` | Upcoming and past. Reply with attending, guests and a hostel room request |
| Magazine | `/magazine` | Issues with contents, and people on the move |
| Giving | `/giving`, `/giving/{slug}` | Funds with progress. A pledge is recorded and no payment is taken. Rupees in Indian grouping, with a rough figure in USD, GBP, SGD or AED |
| Jobs, Mentors | `/jobs`, `/mentors` | Roles posted by alumni; alumni who offer their time |
| Guide | `/guide` | A short user guide and feature list inside the site itself |
| Register, Sign in, Account | `/register`, `/login`, `/account` | Registration waits for the office. Members edit their own record and privacy |
| Admin | `/admin` | Approve registrations and notes; add and edit reunions, chapters, funds, issues, people on the move and the home figures |

<p align="center">
  <img src="docs/phone-preview.jpg" alt="The phone preview section: the heading 'Carry the plaza in your pocket', a ruled list of four screens, and a drawn phone showing the live site with Back, Pause and Next buttons" width="68%">
  &nbsp;
  <img src="docs/mobile.jpg" alt="The home page on a phone, with a bar of quick links at the foot of the screen" width="24%">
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

Open **http://localhost:8080**. The first start downloads the dependencies and fills the database with about 300 invented alumni, 20 chapters, six reunions, four funds and the rest.

To start again from clean demo data, stop the app and delete the `data/` folder.

## Demo sign-in

| Role | Email | Password |
|---|---|---|
| Alumni office (admin) | `admin@alumni.example` | `plaza-admin-2001` |
| Alumna | `ananya.rao@alumni.example` | `plaza-alumna-2012` |

These accounts are created on the first start only. They are demo values, kept in `application.yml`; before showing the site to anyone outside, set your own with the environment variables `APP_DEMO_ADMIN_PASSWORD` and `APP_DEMO_ALUMNUS_PASSWORD` (and delete `data/` so they are applied).

Things to try: register as a new member, try to sign in (you will be told the office has not approved you yet), approve yourself as the admin, then sign in.

## How it is built

```mermaid
%%{init: {'theme':'base','themeVariables':{'fontFamily':'Times New Roman, Times, serif','primaryColor':'#FBFAF7','primaryTextColor':'#171614','primaryBorderColor':'#171614','lineColor':'#B08A4F','secondaryColor':'#F3EFE6','tertiaryColor':'#FBFAF7','edgeLabelBackground':'#FBFAF7'}}}%%
flowchart LR
  B["Browser<br/>HTML, site.css, site.js"] --> S["Spring Security<br/>form login, CSRF, roles"]
  S --> W["web<br/>controllers and form objects"]
  W --> V["service<br/>search, registration, replies, giving"]
  V --> R["repository<br/>Spring Data JPA"]
  R --> D[("H2 file<br/>or PostgreSQL")]
  W --> T["Thymeleaf<br/>layout, fragments, pages"]
  C["config<br/>identity, photos, formats"] --> T
  V --> P["PaymentGateway<br/>stub, takes no money"]
  E["seed<br/>demo data on first start"] --> R
```

| Package | What lives there |
|---|---|
| `config` | Institute identity from `application.yml`, security rules, the photo library, number and date formats |
| `web` | One controller per section, the form objects they validate, and the generic admin add/edit controller |
| `service` | The rules: directory search, registration and approval, reunion replies, pledges, chapter meet times |
| `domain` | JPA entities: `Alumnus`, `Programme`, `Batch`, `Chapter`, `ChapterMeet`, `Reunion`, `Rsvp`, `ClassNote`, `PersonOnTheMove`, `MagazineIssue`, `Fund`, `Pledge`, `Job`, `MentorProfile`, `UserAccount`, `SiteFigure` |
| `repository` | Spring Data interfaces |
| `seed` | The demo data, written once into an empty database |

Three decisions worth knowing:

- **Server-rendered on purpose.** Every page is plain HTML from Thymeleaf. It works with JavaScript off; the script only adds motion, the menu, and the phone preview.
- **Identity is data.** Templates never spell the institute's name. They ask a `site` bean, which reads `application.yml`.
- **Payments are behind an interface.** `PaymentGateway` has one stub that returns a `DEMO-` reference. A real gateway is one new class.

## How the main flows work

**Joining.** A registration creates a record that nobody can see and an account that cannot sign in. The office decides.

```mermaid
%%{init: {'theme':'base','themeVariables':{'fontFamily':'Times New Roman, Times, serif','primaryColor':'#FBFAF7','primaryTextColor':'#171614','primaryBorderColor':'#171614','lineColor':'#B08A4F','edgeLabelBackground':'#FBFAF7'}}}%%
flowchart LR
  A["Fills in /register"] --> B["Record saved,<br/>not yet approved"]
  B --> C{"Office reviews<br/>at /admin"}
  C -- Approve --> D["Appears in the directory,<br/>can sign in"]
  C -- Turn away --> E["Record removed"]
  B -. "tries to sign in early" .-> F["Told to wait<br/>for the office"]
```

**Replying to a reunion, and pledging.** Neither needs an account: a name and an email are enough. Replying again from the same email changes the first reply instead of adding another.

```mermaid
%%{init: {'theme':'base','themeVariables':{'fontFamily':'Times New Roman, Times, serif','primaryColor':'#FBFAF7','primaryTextColor':'#171614','primaryBorderColor':'#171614','lineColor':'#B08A4F','edgeLabelBackground':'#FBFAF7'}}}%%
flowchart LR
  R1["Reunion page"] --> R2["Attending, guests,<br/>hostel room"] --> R3["Reply saved,<br/>count shown to the office"]
  G1["Fund page"] --> G2["Amount in rupees"] --> G3["PaymentGateway stub<br/>gives a DEMO- reference"] --> G4["Fund's progress<br/>and donor count rise"]
```

**Class notes** follow the joining pattern: a signed-in member writes, the note waits, the office publishes or removes it.

## Design and motion

The look comes from an approved static design (`design-reference/home.html`). Structure is made from ruled lines, tables and photographs.

- **Colour.** Paper `#FBFAF7`, ink `#171614`, dark band `#17110E`, muted `#5A554D`, hairline `#CFCAC0`, one accent, gold `#E9B872`.
- **Type.** Times New Roman for headings and text; IBM Plex Sans Condensed, uppercase and spaced, for small labels.
- **Never used.** Rounded cards with icons, pill tags, emoji, icon sets, gradient blobs, drop-shadow cards, stock illustration, placeholder text. Corners are square everywhere except the drawn phone.
- **Motion.** The hero photo drifts in slowly and its text rises line by line; the header frosts after the first scroll; figures count up once; rows and tiles ease in as they enter; chapter rules draw left to right; the giving bar fills. Only `transform` and `opacity` are animated, and all of it stops for anyone who has asked their device for reduced motion.
- **On a phone.** Below 760px a bar at the foot of the screen holds Home, Directory, Reunions, Giving and More; below 900px the header's Menu button opens a full-screen menu. Tap targets are at least 44px.
- **The phone preview.** The phone on the home page is not a picture. It is the same site in a frame, 390 by 844, scaled down. It moves through four screens on a six-second timer that is also the gold line you can see; it stops while you hover, use the keyboard, or scroll away; and it has Back, Pause and Next. You can scroll and tap inside it.

## Make it yours

**Rebrand.** Edit `src/main/resources/application.yml`:

```yaml
app:
  institute:
    name: Your Institute of Management
    office: Alumni and External Relations
    short-name: YIM
    accent: "#E9B872"
    crest-text: Crest
```

Restart, and the header, footer, page titles and magazine covers all change. No template needs editing.

**Change the typeface.** The first lines of `src/main/resources/static/css/site.css` hold it:

```css
--display: 'Times New Roman', Times, 'Liberation Serif', 'Nimbus Roman', serif;
--body: 'Times New Roman', Times, 'Liberation Serif', 'Nimbus Roman', serif;
--dw: 400;        /* heading weight */
--dls: -.012em;   /* heading letter-spacing */
```

For a web font, also add it to the font link in `templates/layout.html`. The original design used Bodoni Moda (`--dw: 600; --dls: -.02em`) for headings and Newsreader for text.

**Change the photographs.**

1. Put two files for each photo in `src/main/resources/static/img`: `name.jpg` (about 1920px wide) and `name-sm.jpg` (about 960px wide).
2. Add a line for it in `config/PhotoLibrary.java`: key, label, alt text, width, height, small width.
3. Use the key where you want it: in a page's `pagehead(...)` line, or pick it in the admin form for a reunion or a magazine issue.
4. Update the credit line in `templates/fragments/footer.html` and the table in `CREDITS.md`.

**Use PostgreSQL.**

```bash
DATABASE_URL=jdbc:postgresql://localhost:5432/alumni DATABASE_USER=alumni DATABASE_PASSWORD=... \
  ./mvnw spring-boot:run -Dspring-boot.run.profiles=postgres
```

## Tests and checks

```bash
./mvnw test
```

Twenty-one tests, against a throwaway in-memory database seeded like the demo:

| Test | What it proves |
|---|---|
| `DirectorySearchTest` | Filters combine, results come 25 to a page in name order, company search is closed to signed-out visitors, and waiting registrations stay out |
| `RegistrationApprovalTest` | A new member is hidden and cannot sign in until the office approves; turning one away removes the record |
| `RsvpTest` | A reply is saved with guests and a room request, a second reply changes the first, and a reunion already held takes none |
| `WebSmokeTest` | The home page shows the seeded content, the phone never shows a phone inside itself, the admin desk sends visitors to sign in, a form without a CSRF token is refused, and unknown addresses get the friendly 404 |

The site was also walked by a script (every internal link, signed out, as a member and as the admin) and opened in a browser at 1360px and 390px to check for sideways scroll, console errors, one `h1` per page and alt text on every image.

## Security

- Passwords are stored as BCrypt hashes.
- CSRF protection is on for every form.
- Everything a visitor types is escaped by Thymeleaf when shown.
- `/admin/**` needs the admin role; `/account/**` and writing a class note need a signed-in member.
- The phone preview frames the site from the same origin only.
- No real secrets are in the repository. The two demo passwords above are placeholders, and the PostgreSQL password comes from the environment.

## Limits of the demo

- No email is sent. Approval and replies show on screen only.
- No payment is taken. A pledge is a record with a `DEMO-` reference.
- Currency figures use fixed, indicative rates from `application.yml`, not live ones.
- Jobs and mentors are lists to read and filter; posting them is not built.
- Photographs are chosen from the photo library, not uploaded.
- Times New Roman ships with Windows and macOS. Devices without it (most Android phones) fall back to their own serif.

## Project map and credits

```
src/main/java/org/institute/alumni/   config, web, service, domain, repository, seed
src/main/resources/templates/         layout, fragments, one file per page, admin/, error/
src/main/resources/static/            css/site.css, js/site.js, img/
src/main/resources/application.yml    identity, demo sign-ins, database, postgres profile
src/test/                             the four test classes
design-reference/                     the approved design and the brief
docs/                                 the banner and screenshots used on this page
```

All people, companies and figures on the site are invented. The photographs are from Wikimedia Commons, show Indian campuses (IIM Ahmedabad and IIT Guwahati), and are used under their Creative Commons licences; authors and licences are listed in [CREDITS.md](CREDITS.md) and in the site footer. For a real institute, replace them with its own.
