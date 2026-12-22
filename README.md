<p align="center">
  <img src="docs/banner.svg" alt="Alumni web app: Find your batchmates. Stay connected. 41,300 alumni, 61 countries, 20 chapters, 35 tools." width="100%">
</p>

<p align="center"><img src="docs/teambytes.png" alt="Team Bytes: build, solve, grow together" width="180"></p>

# Alumni web app

**Live demo:** [https://alumni-mgmt-demo.onrender.com](https://alumni-mgmt-demo.onrender.com)

Sign in there at [/login](https://alumni-mgmt-demo.onrender.com/login) with the accounts under [Demo sign-in](#demo-sign-in); the super admin console is at [/super](https://alumni-mgmt-demo.onrender.com/super). If the site has been idle, the first page can take about a minute.

> **A demo login is refused on the hosted site?** Then the host has its own passwords. A login whose `APP_DEMO_..._PASSWORD` variable is set in the host's **Environment** opens with that value and not with the one printed here. See [Cannot sign in as the super admin](#cannot-sign-in-as-the-super-admin).


## Start with the super admin

The super admin is the top of the platform, and it is yours. Every other login is made from it.

| | |
|---|---|
| **Console** | `/super`: [on the live demo](https://alumni-mgmt-demo.onrender.com/super), or `http://localhost:8080/super` on your own machine |
| **Login ID** | `super@teambytes.example` |
| **Password** | `teambytes-super-2026` |

<p align="center">
  <img src="docs/super-flow.svg" alt="Four steps: the super admin opens Logins and chooses a kind; the login is made and its password shown once; the super admin hands the ID and password to its owner; the same login then works on the website and in the phone app" width="100%">
</p>

| In the console | Address | What you do there |
|---|---|---|
| **Logins** | `/super/logins` | See every login on the platform. Make one of any kind (your own team, an institution's head of office, office staff, events desk, accounts desk, editor, or an alumnus), and the email and password are shown once for you to hand over. Make a new password for anyone, suspend a login, switch it on again |
| **Sign-in set-up** | `/super/signin` | Choose how the mobile code works (demo code `123456`, real SMS, or off), save the Fast2SMS key and test it, save the Google client, and decide whether new people are let in at once |
| **Dashboard and analysis** | `/super`, then **Analysis** | The console opens on a dashboard: six headline figures and five charts for every institution together. **Analysis** has all seventeen charts, for all institutions or one |
| **Institutions** | `/super` | Add a college or school with its first admin; open or close it to new registrations |
| **Set-up** | `/super/institutions/{id}/setup` | Change an institution's name, kind, place and its line for alumni. Switch sections and tools on or off for it. Add the questions only that institution asks its alumni |
| **Tools and features** | `/super/features` | Make a new tool (a list, a discussion or a poll) for every institution or for one |
| **Analytics** | `/super/analytics` | Charts across every institution, or one of them |
| **Admins and privileges** | `/super/admins` | Tick or untick what each office login may do |

The login above is a demo value and this page is public. On a site other people can reach, set your own with `APP_DEMO_SUPER_EMAIL` and `APP_DEMO_SUPER_PASSWORD` (see [Put it online](#put-it-online)), then make each person their own login on the Logins page.

### Cannot sign in as the super admin

The sign-in page says "That email and password do not match our records" for a wrong password and for an email it does not know. On a hosted site the usual reason is that the host was given its own values, so the ones in this README are not the ones it expects.

1. Open the host's settings (on Render: the service, then **Environment**) and look at `APP_DEMO_SUPER_EMAIL` and `APP_DEMO_SUPER_PASSWORD`. If they are there, sign in with those values. The email is `super@teambytes.example` when only the password is set.
2. To choose a new password, change `APP_DEMO_SUPER_PASSWORD` there (ten characters or more) and restart or redeploy. **At every start the site puts this password on the login named by `APP_DEMO_SUPER_EMAIL`**, makes that login if it is missing and switches it on if it was suspended. This is the way back in after a lost password, and it works with PostgreSQL too. Only someone who can change the host's settings can do it.
3. To go back to the demo values printed above, delete the variables and redeploy. Do this only on a site that holds nothing real, because these values are public.
4. The start-up log has one line that begins `Platform team login:`. It names the email the site expects and says whether the password comes from the variable or is the demo one. It never prints a password.

The same holds for `APP_DEMO_ADMIN_PASSWORD` and `APP_DEMO_ALUMNUS_PASSWORD`: when they are set, the college admin and the alumna in the table open with those values. Those two are read only when the database is first made; afterwards the super admin makes a new password for anyone on the **Logins** page.

Built by **Team Bytes**. The Team Bytes mark is the site's crest, browser icon and footer logo (`static/img/teambytes*.png`).

**One alumni platform for Indian colleges and schools.** Find a batchmate, reply to a reunion, post or find a software job, talk to a senior, back the student startup seed fund, vote in the association's election, and carry an alumni card. It runs on a laptop with one command, and it works the same on a phone.

It has **three tiers**. The **platform team** (super admin) adds colleges and schools, gives each one an admin login, and decides what that admin may do. Each **institution's admin** approves its own alumni and runs its own records, and sees no other institution's. **Alumni** register with their own college or school and sign in once it approves them.

It is a **demo**: the institutions (the main one is "Your Institute of Technology", YIT), their alumni and the figures are invented. One settings file gives it a real institute's name.

| | |
|---|---|
| **Run** | `./mvnw spring-boot:run`, then open `http://localhost:8080` |
| **Stack** | Java 25, Spring Boot 4.2, Spring MVC, Thymeleaf, Spring Data JPA, Spring Security, H2 (PostgreSQL profile included) |
| **Front end** | Hand-written CSS and plain JavaScript (two small files and a service worker). No framework, no build step |
| **Look** | Poppins, crimson `#C8102E`, rounded panels and pill buttons, photographs from all over India |
| **Roles** | Super admin (platform team), institution desks with seven separate privileges, alumni. The super admin makes and manages every login; an institution's admin hands out logins inside its own institution |
| **Analysis** | A dashboard on the first page for the super admin and for each admin, and a full analysis page: 17 charts of six kinds (figures with a trend, lines, a split bar, columns, ranked bars, meters), each with a table view |
| **Sign-in** | Email with a password, any mobile number with a 6-digit code (`123456` in the demo), or Google. Register with the form, a mobile number or Google |
| **On a phone** | Installs from the browser and opens full screen like an app, with a back button and a tab bar. An offline page. No app store |
| **AI** | The helper answers through Google Gemini, called from the server only; the key stays in a local file that is not in the repository |
| **Size** | 35 tools, 3 institutions, 312 invented alumni, 20 chapters, 6 reunions, 5 funds, 87 automated tests |

<p align="center">
  <img src="docs/home.jpg" alt="The home page: the headline 'Find your batchmates. Stay connected.' over a campus photograph, a search bar, a small live phone with a 'Try our phone app' button, and a clear header" width="100%">
</p>

## Contents

First: [Start with the super admin](#start-with-the-super-admin)

1. [The problem](#the-problem)
2. [Who it is for, and why it helps](#who-it-is-for-and-why-it-helps)
3. [What is in it](#what-is-in-it)
4. [The three tiers](#the-three-tiers)
5. [The app preview and the portfolios](#the-app-preview-and-the-portfolios)
6. [Install it as an app](#install-it-as-an-app)
7. [Run it](#run-it)
8. [Demo sign-in](#demo-sign-in)
9. [Put it online](#put-it-online)
10. [How it is built](#how-it-is-built)
11. [How the main flows work](#how-the-main-flows-work)
12. [Design and motion](#design-and-motion)
13. [Make it yours](#make-it-yours)
14. [Tests and checks](#tests-and-checks)
15. [Security](#security)
16. [Before it is used for real](#before-it-is-used-for-real)
17. [Project map and credits](#project-map-and-credits)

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
| **The platform team** | A console: add a college or school, make its admin login, tick its privileges, suspend a login, make a new password | One place to run many institutions, with every action in the log |
| **An institution's alumni office** | One desk for its own institution: approve members and posts, publish all at once, reports, a CSV export, an activity log, the tool shelf | It sees only its own people and records; nothing appears without the office |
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
| Home | `/` | A campus film plays once in the hero, then campus photographs take turns; search, a small live phone, "Please try our phone app" with an **Install the app** button, alumni news that keeps itself up to date (a story of the day, the latest headlines, live figures), alumni portfolios, tools, batch news, reunions, city chapters, the startup seed fund, and the phone that scrolls with you |
| App preview | `/phone` | The live site in a phone frame with a status bar; a code to scan, an **Install the app** button, three phone sizes, and 25 screens in six groups (two alumni portfolios among them) that switch the phone and can tour by itself |
| Super admin | `/super` | The platform team's console: institutions, admin logins and privileges |
| Directory | `/directory` | Filters by name, programme, year, city, country. Signed-out visitors see name, programme, year and city only |
| Chapters | `/chapters` | 14 Indian cities and 6 abroad; the next meet in the chapter's time and yours |
| Reunions | `/reunions` | Reply with attending, guests and a hostel room |
| Giving | `/giving` | The alumni startup seed fund and four more. A pledge is recorded; no money is taken |
| Jobs, Mentors | `/jobs`, `/mentors` | Software, data, product and startup roles and internships; seniors who give an hour |
| Guide | `/guide` | Short user guide and feature list inside the site |
| Admin | `/admin` | An institution's own desk: Requests, Reports, Tool shelf, Activity log, Records. Each needs its privilege |
| Register | `/register` | Choose your college or school; the registration goes to that institution's office |

**The helper (AI).** A small robot in the corner of every page. Type a question in English, Hindi or Hinglish and it answers in the same language, in a few lines, with a link to the right page. The question goes to this site's own server (`POST /helper/ask`), which asks Google Gemini and sends back only the answer, so the API key never reaches a browser. It is told what the site is and which pages exist, and a link is kept only if it names one of those pages. It keeps the last six turns of the conversation, takes at most 300 characters and 30 questions an hour from one visitor, and is told never to ask for a password or OTP. With no key, or if the call fails, it answers from the fixed list in `config/HelpDesk.java` instead, as before. Setting the key is under [Run it](#run-it).

<p align="center">
  <img src="docs/news.jpg" alt="Alumni news from across India: a black and white photo waits on the left, the main photo in colour, its story beside it with arrows, a progress line and Pause" width="49%">
  <img src="docs/helper.jpg" alt="The alumni helper open in the corner, labelled 'AI by Google Gemini', answering a Hinglish question about software jobs in Hinglish, with a link to the jobs page" width="49%">
</p>

## The three tiers

```mermaid
flowchart TB
  S["Platform team (super admin)<br/>/super"] -->|"adds the institution,<br/>makes its admin login,<br/>ticks its privileges"| A1["College admin<br/>/admin"]
  S --> A2["School admin<br/>/admin"]
  A1 -->|"approves and manages<br/>only its own"| M1["That college's alumni"]
  A2 -->|"approves and manages<br/>only its own"| M2["That school's alumni"]
  M1 -. "register, choosing the college" .-> A1
  M2 -. "register, choosing the school" .-> A2
```

- **Super admin.** Signs in and lands on `/super`. Adds a college or school with its first admin; the password is typed, or made by the console and **shown once** (it is stored only as a BCrypt hash, so it cannot be shown again). Can change an admin's privileges, suspend a login, make a new password, close an institution to new registrations, and do anything an admin can, for every institution.
- **Seven privileges**, ticked per admin login: Members (approve registrations), Posts (read posts and class notes, post in office tools), Reunions and chapters, Funds and money, Magazine and home page, Reports and exports, Settings. A page an admin was not given answers 403 and its link is not shown. A change applies on the admin's next click, because the account is read afresh on every request.
- **Scope.** An institution's admin sees and decides only its own registrations, members, class notes, tool posts, reunions, chapters, funds, magazine issues and alumni news; the CSV export holds only its own members. Opening or saving another institution's record answers 403, and a form cannot move a record to another institution.
- **Alumni** choose their college or school on the registration form. Only open institutions are listed.
- **What is shared.** The community pages (directory, jobs, mentors and the tool boards) are one network across institutions in this demo, and the four home page figures belong to the platform, so only the super admin changes them.

<p align="center">
  <img src="docs/super-console.jpg" alt="The super admin console: the three tiers, counts, and a card for each institution with its alumni, waiting registrations, admin login and privileges" width="49%">
  <img src="docs/super-privileges.jpg" alt="One institution in the console: its admin login with privilege checkboxes, Suspend login, Make a new password, and a form to add another admin" width="49%">
</p>

## The app preview and the portfolios

The phone is not a picture or a video. It is this site, loaded live in a frame and drawn inside a phone with a status bar (the real time, signal, Wi-Fi, battery), so every button inside it works.

- **On `/phone`**, three columns. Left: what it is, a **code to scan** that opens the site on your own phone, Android / iPhone / Laptop, and a **phone size** switch (iPhone 15/16 at 393 by 852, Galaxy S24 at 360 by 780, Pixel 8 at 412 by 915) that resizes the frame. Centre: the live phone, with Previous, Next and Pause. Right: **In the app**, a list of screens; choosing one shows it in the phone. Left alone, it tours the list by itself.
- **The code to scan.** When the page is opened on `localhost`, the code carries the computer's address on the local network instead (for example `http://192.168.1.13:8080/`), so a phone on the same Wi-Fi can open it. Once it is open there, install it (see [Install it as an app](#install-it-as-an-app)). (Your firewall must allow port 8080 for this.)
- **On the home page** (`#on-your-phone`) the stage stays still while you scroll: the phone rises, campus photographs float past, a line lights up word by word, and the three steps (register, jobs, tools) play with the page scrolling inside the phone. A small robot says what you are looking at.
- **Alumni portfolios.** The last two screens load the live portfolio websites of two alumni, Adarsh Singh Chauhan and Ansh Dubey (software development engineers). They are listed under `app.portfolios` in `application.yml`; add or remove lines there. Outside sites load in a sandboxed frame.
- **Inside the phone** a link, a form, a sign-in or a redirect keeps the phone layout (`embed=1` is carried through by `config/EmbedFilter.java` and the script).
- With reduced motion the tour does not start by itself. On a phone-sized screen there is no frame: the list opens each page directly.

<p align="center">
  <img src="docs/app-preview.jpg" alt="The app preview page: on the left a title, a QR code to scan, Android, iPhone and Laptop chips and three phone sizes; in the centre the directory running live in a phone with a status bar; on the right the list of screens with coloured edges" width="72%">
  <img src="docs/mobile.jpg" alt="The home page on a phone: headline, buttons, the search bar, and a tab bar with icons for Home, Directory, Jobs, Tools and More" width="20%">
</p>

## Install it as an app

On a phone the site is meant to be used as an app, not as a web page in a browser tab. It installs straight from the browser.

<p align="center">
  <img src="docs/install-app.svg" alt="Three phones. One: the site in the browser with an offer that says Use it as an app and an Install button. Two: the Alumni icon on the home screen. Three: the site open full screen with a back button and a tab bar, and no address bar" width="92%">
</p>

| Phone | How |
|---|---|
| **Android** (Chrome, Edge, Samsung Internet) | Open the site and press **Install** on the offer above the tab bar, or **Install the app** in the menu, on the home page or on `/phone`. One press, then **Install** |
| **iPhone or iPad** (Safari) | Press the same button: it shows the steps. **Share**, then **Add to Home Screen**, then **Add** |
| **Computer** (Chrome or Edge) | Press **Install the app**, or the install icon in the address bar. It opens in a window of its own |

What changes once it is opened from its icon:

- **Full screen.** No address bar and no browser buttons. On Android the status bar takes the site's colour.
- **A back button** at the top left of every screen except Home, and an **account button** at the top right (Sign in, or your account).
- **The tab bar** at the foot: Home, Directory, Jobs, Tools and More.
- **A short footer.** The long list of links goes, because the tab bar and the menu have them. The demo note and the photo credits stay.
- **Shortcuts.** On Android, press and hold the icon for Directory, Jobs, Tools and Sign in.
- **Offline.** When the connection goes, the open page says so in a small note. Opening another page shows a "You are offline" page with a **Try again** button, and it opens the page by itself when the connection is back.

<p align="center">
  <img src="docs/app-install.jpg" alt="The home page in a phone browser with the offer above the tab bar: Use it as an app, full screen, from your home screen, an Install button and a close button" width="24%">
  &nbsp;&nbsp;
  <img src="docs/app-open.jpg" alt="The directory opened as an app: a round back button at the top left, an account button at the top right, the search form, and the tab bar with Directory lit" width="24%">
</p>

How it works: `static/manifest.json` describes the app (name, icons, full-screen display, shortcuts), `static/sw.js` is the service worker a browser asks for before it offers to install, and `static/js/app.js` runs the Install buttons, the back button and the offline note. `static/offline.html` is the offline page.

**What is kept on the phone.** Only public files: the offline page, stylesheets, scripts and pictures. **No page is ever kept.** Every page is asked from the server each time, so nobody's account, directory or office page is stored on the phone, and signing out leaves nothing behind.

**What it is not.** It is an installed web app, not a Play Store or App Store download, so there is no APK or store listing. It needs the internet to show its pages. Installing needs `https` (the live site has it) or `localhost`. A phone that opens the computer's Wi-Fi address over plain `http` can add a shortcut, but the browser does not offer the install there: use the live address to try it properly.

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

Open **http://localhost:8080**. The first start fills the database with three institutions, about 310 invented alumni, 20 chapters, reunions, funds, jobs and an entry or more in every tool. That takes a few seconds after the server is up: wait for the line `Demo data is ready` in the terminal before signing in.

To start again from clean demo data, stop the app and delete the `data/` folder.

**Switch the AI helper on (optional).** Get a Gemini API key from Google AI Studio and give it to the app in one of two ways. Never put it in `application.yml` or commit it.

```yaml
# secrets.yml, next to pom.xml. This file is in .gitignore.
app:
  ai:
    key: your-key-here
```

or set the environment variable `GEMINI_API_KEY` before starting (on a host, see [Put it online](#put-it-online)). `GEMINI_MODEL` changes the model (default `gemini-3.5-flash-lite`). Without a key the helper still works, from its fixed list.

**Use your own campus film.** The hero plays `static/video/campus.webm` once, then the photographs. Put your own file in `src/main/resources/static/video/` and set `app.hero-video` and `app.hero-poster` in `application.yml`; leave `app.hero-video` empty for photographs only.

## Demo sign-in

| Role | Email | Password |
|---|---|---|
| **Super admin** (platform team) | `super@teambytes.example` | `teambytes-super-2026` |
| College admin, YIT (every privilege) | `admin@alumni.example` | `plaza-admin-2001` |
| School admin, Sunrise Public School (Members, Posts, Reunions and chapters) | `school.admin@alumni.example` | `sunrise-admin-2026` |
| College admin, Deccan College of Engineering (Members, Reports and exports) | `dce.admin@alumni.example` | `deccan-admin-2026` |
| Alumna (Ananya Rao, B.Tech 2012, YIT) | `ananya.rao@alumni.example` | `plaza-alumna-2012` |

Sign in at `/login`: **http://localhost:8080/login** on your own machine, **https://alumni-mgmt-demo.onrender.com/login** on the live demo. After signing in, the super admin lands on `/super`, an admin on `/admin`, and alumni on `/account`.

**Three ways to sign in**

| Way | What you do | Who can use it |
|---|---|---|
| Email | Type the email and the password. The eye button in the password box shows what you typed | Everyone |
| Mobile number | Press **Mobile number**, type any mobile number, then the six-digit code. In the demo the code is `123456` for every number and nothing is sent. No password is asked. A number that is new goes on to the registration form | Any member; in the open demo, anyone |
| Google | Press **Continue with Google** | Alumni and institution admins whose registered email is that Google account. The super admin signs in with its password only |

A number can be typed as `55501 02012`, `+91 55501 02012` or `05550102012`; without a country code it is read as an Indian number.

**The code, in the demo.** The code is `123456` for every number and the page says so. A number that is on no account is not turned away: after the code its owner fills in the registration form, with the number kept, and is signed in at once. That makes the site easy to show, and it also means anyone who knows a member's number can sign in as them. It is for a demo only.

**The code, for real.** The super admin opens **Sign-in set-up** (`/super/signin`), saves a Fast2SMS API key, presses **Check the key** and **Send a test message**, then chooses **Real SMS**. From then on a new random code goes to the phone each time and is never shown. It is six digits, good for five minutes and five tries, kept only as a salted hash and tied to the browser that asked for it. A number gets one code in 30 seconds and five an hour; one network address gets eight in ten minutes; numbers that are on no account share sixty an hour across the site, so the site cannot be used to send messages to strangers. Only alumni sign in this way: admins and the super admin use a password. Twilio (`TWILIO_ACCOUNT_SID`, `TWILIO_AUTH_TOKEN`, `TWILIO_FROM`) sends outside India. Neither service was tried with a real account while building this; the Fast2SMS calls follow its documentation.

**New people.** With **Let new people in at once** ticked (the demo's setting), someone whose mobile number or Google email has just been confirmed is approved and signed in as soon as the form is filled in. A plain form with an email and password still waits for the office. Untick it, or start the site with `APP_DEMO_OPEN_JOIN=false`, and the institution's office approves every registration, which is right for a real institution.

**Google** needs a Google client first. The super admin makes one in Google Cloud and saves its ID and secret on **Sign-in set-up**, which shows the exact return address to give Google; no restart is needed. Until then the button says it is not switched on. This was checked up to the hand-over to Google, not with a real Google account.

**Registering.** `/register` has the form, with an optional mobile number. **Continue with Google** on that page fills in the name and the email Google confirmed and asks for no password; that member then signs in with Google. Either way the registration waits for the institution's office.

**The super admin's pages**

The platform team keeps this login. Nobody registers as an admin: the super admin makes every office login, and can make a member's too.

| Page | Address | What you do there |
|---|---|---|
| Console | `/super` | See every college and school with its alumni, waiting registrations, admin logins and their privileges |
| Logins | `/super/logins` | Everyone who can sign in, with filters and search. **Make a login** of any kind and hand over the email and password shown once; **Make a new password**; **Suspend** or **Switch on** |
| Sign-in set-up | `/super/signin` | **Mobile code**: demo code `123456`, real SMS, or off; let new people in at once or not. **Fast2SMS**: save the API key, choose how it sends (Quick SMS, an OTP template or a DLT template), check the key, send a test message. **Google**: the steps, the return address to copy, the client ID and secret. A key or secret is never shown again |
| Add a college or school | `/super/institutions/new` | Give its name, kind and place, and make its first admin login |
| One institution | `/super/institutions/{id}` (press its card) | Its admins and their privileges, another admin, the registrations waiting, close it to new registrations |
| Set-up | `/super/institutions/{id}/setup` | **Details** (name, short name, kind, city, state, a line for its alumni), **Sections** (tick what its people get), **Fields** (its own questions) |
| Tools and features | `/super/features` | Make a tool and choose who it is for; change it; take it off the shelf |
| Analysis | `/super/analytics` | Every chart, for all institutions together or the one picked in the filter. The console's own first page opens on a dashboard of five of them |
| Every admin login | `/super/admins` | All admins across the platform, by institution, and what each privilege allows |
| An institution's desk | `/admin` | The super admin can also do everything an admin can, for every institution |

### An institution admin's Logins and Dashboard

The college or school you gave an admin login to can hand out logins itself, so the platform team does not have to make every one.

| Page | Address | Who | What it does |
|---|---|---|---|
| Dashboard | `/admin` | An admin with **Reports** | The first page of the desk: members joining (line), how the membership divides by programme (split bar), by decade (columns), top cities (ranked bars), and logins (meters), for its own institution only |
| Analysis | `/admin/insights` | An admin with **Reports** | All fifteen charts for its institution, each with a table view |
| Logins | `/admin/logins` | An admin with **Members** | The logins of its own institution. **Make a login** for a member; a head of office (who also holds **Settings**) can make desks under it: office staff, events desk, accounts desk, editor. **Make a new password** and **Suspend** work on members and on desks below its own |

The password is shown once, to hand over; the same login works on the website and in the phone app. What an admin cannot do from here: make a head of office or a platform login, reach another institution, or change a login that holds as much as its own. Those stay with the super admin.

**Kinds of login.** Platform team (everything). Head of the alumni office (all seven privileges for one institution). Office staff (Members, Posts). Events desk (Reunions and chapters, Posts). Accounts desk (Funds and money, Reports and exports). Editor (Magazine and home page, Posts). Alumnus (a member, approved at once). The privileges of an office login can be changed afterwards, one by one.

**What keeps it safe.** A password is stored only as a BCrypt hash, so it is shown once and cannot be shown again; a lost one is replaced. You cannot suspend the login you are signed in with, and the last platform login that is on cannot be suspended, so the platform cannot lock itself out. A suspended login loses the admin desk at once, even in a browser that was already signed in. A registration still waiting is approved at the admin desk, not switched on from the Logins page. Every one of these actions is written to the activity log with the name of who did it.

**Sections, fields and tools for one institution**

- **Sections.** Untick Jobs for one college and its members and its admin no longer have Jobs in their menus; the page tells them it is not switched on for their institution. Other institutions, visitors and the platform team are not affected.
- **Fields.** A question only that institution asks: short text, long text, number, date, one from a list, or yes or no; required or optional; on the registration form or only on the Account page; on the profile or only for the office. Answers show beside each waiting registration and as columns in the CSV export.
- **Tools.** A tool made in the console gets an address under `/tools`, its own form labels, a reading queue for the office when members' posts are read first, and can be for one institution only.

These accounts are created on the first start only. They are demo values, kept in `application.yml`; before showing the site to anyone outside, set your own with the environment variables `APP_DEMO_SUPER_EMAIL`, `APP_DEMO_SUPER_PASSWORD`, `APP_DEMO_ADMIN_PASSWORD`, `APP_DEMO_SCHOOL_ADMIN_PASSWORD`, `APP_DEMO_COLLEGE_ADMIN_PASSWORD` and `APP_DEMO_ALUMNUS_PASSWORD` (and delete `data/` so they are applied). The super admin's pair is the exception: when `APP_DEMO_SUPER_PASSWORD` is set it is applied at every start, with no need to delete anything. Once a variable is set, the password printed here no longer opens that login. A variable left empty is not used: the login gets a random password and the log says so.

**Things to try**

1. Signed out: open `/tools/polls` and press **Sign in**. After signing in you come straight back to the poll. Vote once; the button goes away.
2. As the alumna: post in Local issues or Alumni businesses. It waits for the office.
3. As the admin: open `/admin/tools`, publish it, then see the line in `/admin/log`.
4. Open `/tools/card` for the alumni card, `/tools/expense-ledger` for the public ledger.
5. Register a new member, try to sign in (you are told to wait), approve yourself as the admin.
6. As the super admin: open `/super`, press **Add a college or school**, and note the login shown once. Sign in with it in another browser.
7. As the school admin: open `/admin/funds` (not allowed). As the super admin, tick **Funds and money** for that login and save. Reload: it opens.
8. Register as an alumnus of Sunrise Public School. The school admin sees the request; the YIT admin does not.
9. Ask the helper "mujhe software ki job chahiye" (with a key set, the answer comes from the AI).
10. Open `/phone`, change the phone size, and scan the code with your phone on the same Wi-Fi.
11. On `/login`, press **Mobile number**, type `55501 02012` and the code `123456`: you are the alumna.
12. Type a mobile number of your own and `123456`. It is new, so the registration form opens with the number kept; fill it in and you are signed in at once.
13. As the super admin: open `/super/logins`, make an **Office staff** login for Deccan College, and sign in with it in another browser. It opens the admin desk but not Funds.
14. On the same page press **Suspend** on that login, then reload the other browser: the admin desk is closed to it.
15. Open **Set-up** for YIT, untick **Jobs and referrals** and save. As the alumna, Jobs is gone from the menus; signed out, it is still there.
16. In **Set-up**, add a field "Hostel block" (one from a list, required). Open `/register`, choose YIT, and the question is on the form.
17. Open `/super/features` and make a tool called "Placement stories". It is on `/tools` at once.

## Put it online

The repository has a `Dockerfile` (it builds the jar with JDK 25 and listens on the port the host gives in `PORT`) and a `.dockerignore` that keeps `secrets.yml`, `data/` and build output out of the image. The live demo runs this way on Render, built from the `main` branch.

**On Render**

1. Make a **Web Service** from this repository with the **Docker** runtime.
2. Under **Environment**, add the variables in the table below.
3. A push to `main` starts a new build when auto-deploy is on. If the site still shows the old version, open the service in the Render dashboard, press **Manual Deploy**, then **Deploy latest commit**, and read the build log there.

| Variable | What it does |
|---|---|
| `APP_DEMO_SUPER_EMAIL`, `APP_DEMO_SUPER_PASSWORD` | **Set these first, and keep a note of them.** The super admin login in this README is public. With your own email and password here, only your team can open `/super` on the public site, and the README password stops working there. Applied at every start, so changing the password here and redeploying is also how a lost one is replaced |
| `APP_DEMO_ADMIN_PASSWORD`, `APP_DEMO_SCHOOL_ADMIN_PASSWORD`, `APP_DEMO_COLLEGE_ADMIN_PASSWORD`, `APP_DEMO_ALUMNUS_PASSWORD` | Your own passwords for the other demo logins, read when the database is first made. With one of these set, the README password for that login is refused |
| `GEMINI_API_KEY` | Switches the AI helper on. Without it the helper answers from its fixed list |
| `GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET` | Switch **Continue with Google** on (steps below) |
| `FAST2SMS_API_KEY` and `FAST2SMS_OTP_ID`, or `TWILIO_ACCOUNT_SID`, `TWILIO_AUTH_TOKEN` and `TWILIO_FROM` | Send the mobile sign-in code by SMS |
| `APP_DEMO_OTP_ON_SCREEN=false` | Locks the demo code `123456` off for good. Set this on any site with real members |
| `APP_DEMO_OPEN_JOIN=false` | The office approves every registration; a new number or Google email is no longer let in at once. Set this on any site with real members |
| `SPRING_PROFILES_ACTIVE=postgres`, `DATABASE_URL`, `DATABASE_USER`, `DATABASE_PASSWORD` | Keep the data in PostgreSQL. `DATABASE_URL` is the JDBC form, `jdbc:postgresql://host:5432/name` |

Good to know:

- **Is the new version live?** Open `/super` while signed out. The sign-in page means the current build is running; "page not found" means an older build is still being served.
- **The data starts again on each deploy.** With the default file database the data lives inside the container, so a new deploy or a restart builds the demo data again, and anything added through the site (an institution, an admin login, a registration) is gone. Use the PostgreSQL profile to keep it. For the same reason, a password changed in the environment applies from the next deploy.
- **A slow first page.** On a free plan the service sleeps when idle; the first page after that can take about a minute.
- **https.** The app reads the proxy's forwarded headers, so redirects, the code to scan on `/phone` and Google's return address all use the public `https` address.

**Google sign-in**

1. In the Google Cloud console open **APIs & Services**. Set up the **OAuth consent screen** (External), then **Credentials**, **Create credentials**, **OAuth client ID**, of type **Web application**.
2. Under **Authorised redirect URIs** add both of these (with your own address in place of the second):
   - `http://localhost:8080/login/oauth2/code/google`
   - `https://alumni-mgmt-demo.onrender.com/login/oauth2/code/google`
3. Give the client ID and secret to the app: `GOOGLE_CLIENT_ID` and `GOOGLE_CLIENT_SECRET` in the host's environment, or on your own machine in `secrets.yml`:

```yaml
app:
  google:
    client-id: your-client-id.apps.googleusercontent.com
    client-secret: your-client-secret
```

Restart, and **Continue with Google** goes to Google. A Google account whose email is already registered and approved is signed in as that member or admin; an unknown one is taken to the registration form. While the consent screen is in "Testing", only the test users you list in Google Cloud can use it.

## How it is built

```mermaid
flowchart LR
  B["Browser<br/>HTML, site.css, site.js"] --> F["EmbedFilter<br/>keeps the phone layout"]
  F --> S["Spring Security<br/>password or Google sign-in, CSRF, three roles"]
  S --> P["PrivilegeGuard and Access<br/>privilege per page, scope per institution"]
  P --> W["web<br/>controllers and forms"]
  W --> AI["AiHelper<br/>server-side call"] --> GM(["Google Gemini"])
  W --> V["service<br/>search, registration, replies, giving, reports"]
  V --> R["repository<br/>Spring Data JPA"]
  R --> D[("H2 file<br/>or PostgreSQL")]
  W --> T["Thymeleaf<br/>layout, fragments, pages"]
  C["config<br/>identity, tools, photos, helper"] --> T
  E["seed<br/>demo data on first start"] --> R
```

| Package | What lives there |
|---|---|
| `config` | Institute identity from `application.yml`, security rules, `PrivilegeGuard` (which privilege each admin page needs), `Access` (who is signed in, their privileges and their institution), `ToolShelf` (the 35 tools), `HelpDesk` (facts the helper knows), `GoogleSignIn` (what the site does once Google has confirmed a visitor), `Phones` (one form for every mobile number), `EmbedFilter`, `QrCodes`, the photo library, formats |
| `web` | One controller per section, `SuperController` for the platform console, `AdminController` and `OfficeController` for an institution's desk, `AdminCrud` for its records, `ToolsController` for every board, `HelperController` for the AI question box, form objects |
| `service` | Directory search, registration and approval, `PlatformService` (institutions, admin logins, privileges), `AiHelper` (the Gemini call), reunion replies, pledges, reports, the activity log |
| `domain` | JPA entities: `Institution`, `UserAccount` (role, institution, privileges), `Alumnus`, `Chapter`, `Reunion`, `Rsvp`, `Fund`, `Pledge`, `Job`, `MentorProfile`, `ToolEntry`, `ToolVote` and more. `Owned` marks a record that belongs to one institution |
| `repository` | Spring Data interfaces |
| `seed` | The demo data, written once into an empty database; `PlatformSeeder` adds the super admin, three institutions and their admins |

Decisions worth knowing:

- **Server-rendered on purpose.** Every page is plain HTML from Thymeleaf and works with JavaScript off; the script adds motion, the menu, the carousel, the helper and the phone.
- **One engine for most tools.** A tool is one line in `ToolShelf`: its kind (board, thread, poll, ledger or link), whether the office alone posts, whether posts wait for approval, whether replies are private. One controller and one template serve all of them.
- **Identity is data.** Templates never spell the institute's name; they read `application.yml`.
- **Payments are behind an interface.** The stub returns a `DEMO-` reference; a real gateway (UPI, cards) is one new class.
- **Access is checked on the server, twice.** Spring Security checks the role (`/super/**` super admin only, `/admin/**` admins). Then `PrivilegeGuard` checks the privilege the page needs, and each action checks that the record belongs to the admin's own institution. Hiding a link is only a courtesy.
- **The database** is created and updated by Hibernate from the entities (`ddl-auto: update`): tables `institution`, `user_account`, `account_privilege`, `alumnus` and the rest. H2 in a file by default; the `postgres` profile uses PostgreSQL with the same code.

## How the main flows work

**Joining.** A registration names the member's college or school, and creates a hidden record and an account that cannot sign in. That institution's office decides.

```mermaid
flowchart LR
  A["Fills in /register,<br/>choosing the institution"] --> B["Saved, not yet approved"]
  B --> C{"That institution's office<br/>reviews at /admin"}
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

**The news on the home page.** The stories are the approved posts of the **Alumni news** tool (`/tools/milestones`), newest first, so the section changes when the office publishes one. One story a day is put first as the "Story of the day" (the pick changes at midnight, India time), a story under two days old is marked "New", and a line of figures above is read from the database as it stands (the next reunion and the days to it, open jobs, members who joined this month, mentors, stories this week). The page asks `/news/latest.json` every minute and when you come back to the tab, and a new story slides in without a reload. The people and places are invented, like the rest of the demo: no outside news is pulled in.

**Voting.** One vote per account per poll or election; the site records that you voted, not what you chose.

**Signing in from a tool.** "Sign in" on any board goes to `/tools/{key}/join`, which needs a sign-in, so you return to the same board afterwards. Inside the phone the same happens in the phone layout.

## Design and motion

- **Colour.** White paper, ink `#171614`, dark band `#17110E`, crimson accent `#C8102E`, soft tinted tiles for tools.
- **Type.** Poppins, bold for headings.
- **Shapes.** Rounded panels, pill buttons, a rounded search bar, a tab bar with line icons on phones.
- **Header and footer.** The header is clear over the photograph at the top of a page and turns to light frosted glass once you scroll. The footer has the Team Bytes logo, four columns of links and the photo and film credits.
- **Photographs and film.** 20 photographs of Indian campuses and convocations: Ahmedabad, Indore, Bengaluru, Mumbai, Varanasi, Kharagpur, Kolkata, Pilani, Kanpur and Guwahati. No tourist places. The hero opens with a short film of the IIT Kharagpur campus during its Spring Fest.
- **Motion.** The campus film plays once, then the hero photographs crossfade and drift, and the headline rises line by line; a thin line shows how far down the page you are; figures count up; tiles and rows rise as they enter; the news carousel keeps moving, with photographs in black and white until they reach the main place, where they turn to colour; the phone scrolls with you; the robot blinks and nods. Only `transform` and `opacity` are animated, with one easing curve, and everything stops for anyone who asks for reduced motion.
- **On a phone.** Below 760px a tab bar holds Home, Directory, Jobs, Tools and More, each with its icon; the header's Menu opens a full-screen menu. Tap targets are at least 44px.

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

Restart, and the header, footer, titles and the app preview change. No template needs editing.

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

93 tests, against a throwaway in-memory database seeded like the demo. They never call the AI service or Google (the test settings give them no key).

| Test | What it proves |
|---|---|
| `DirectorySearchTest` | Filters combine, results come 25 to a page in name order, company search is closed to signed-out visitors, waiting registrations stay out |
| `RegistrationApprovalTest` | A new member is hidden and cannot sign in until approved, and belongs to the institution chosen; turning one away removes the record |
| `HierarchyTest` | Only the super admin reaches `/super`; an admin opens only what its privileges allow; a privilege change applies at once and a suspended admin is shut out; an admin decides only its own institution's registrations; records belong to an institution and a form cannot move them; the super admin adds an institution with its admin and the password is only stored hashed; registering needs an institution; the helper falls back without a key, needs the CSRF token, and keeps only links to known pages |
| `SignInOptionsTest` | A mobile number reads the same however it is typed; a member signs in with a one-time code and no password; a wrong, used or expired code is refused, and so are too many tries; a code is no use in another browser; admins cannot sign in by code; registering with a number makes it a sign-in; the profile phone cannot be someone else's; Google stays off without a client |
| `RsvpTest` | A reply is saved with guests and a room, a second reply changes the first, a past reunion takes none |
| `LoginsTest` | Only the super admin sees and makes logins; a login of each kind is made and its shown password works; a desk gets the privileges of its kind and no more; a refused request changes nothing and never echoes the password; a password is replaced; a login is suspended and switched on; the platform cannot lock itself out |
| `OfficeLoginsTest` | An institution's admin sees only its own institution's logins; a head of office hands out a member login that works and stays in its institution whatever the form sends; it hands out desks below its own and is refused a head of office or a platform login; a desk without Settings hands out member logins only, and one without Members none; an admin cannot replace the password of, or suspend, the platform team, another institution's login, a peer or itself; inside its institution it can; the dashboard is on the first page of the console and of the desk, and a desk without Reports gets no charts |
| `OpenDemoTest` | A new number uses the demo code, registers and is signed in at once, and the form cannot swap in another number; a wrong code is still refused; a plain form still waits for the office; a new Google email registers and is signed in; a number on an office login never signs in by code; only the platform team opens Sign-in set-up and its choices take effect at once; a saved key or secret is never shown again; Google is off until a client is saved and then the button leads to Google |
| `NewsTest` | The home page carries the news and says where to ask for more; anyone can read the feed and it is never cached by the browser; one story a day is put first; a story the office passes leads the feed and one still waiting is left out; many readers at once are served from one reading |
| `PlatformLoginTest` | With no `APP_DEMO_SUPER_PASSWORD` a start leaves the super admin login alone; with it, a start puts that password in place after a lost password and a suspension, and the README password is then refused; an email that is new becomes a platform login; a member's login is never turned into one; an empty variable is not used and no login ever opens with no password; a refused sign-in says how to check what was typed and names no password |
| `PhoneAppTest` | The manifest says the app opens full screen and its icons exist; the service worker is served from the top of the site, asks the server for every page and keeps only stylesheets, scripts and pictures; the offline page stands alone and shows nothing of the signed-in person; every page offers to install; a page inside the phone preview does not |
| `SetupTest` | Only the super admin sets an institution up; details change and a taken short name is refused; a section switched off is gone for that institution's people and nobody else; an institution's own question is asked, checked, shown to the office and exported; a member's answers show only to those meant to see them; a tool made in the console works like the built-in ones and one made for a single institution is for its people only |
| `InsightsTest` | A report counts only the institution it is for; an admin gets their own institution whatever the address says; chart scales end on a round number above the data |
| `ToolsTest` | Visitors see 30 tools (the 5 office tools stay hidden), office-only lists refuse alumni posts, "Sign in" brings you back, redirects inside the phone keep the phone layout, `/phone` has the live phone, the code to scan and three sizes (and no hand or RSVP button), the helper is on every page but not inside the phone |
| `WebSmokeTest` | Home content, no phone inside the phone, the admin desk asks visitors to sign in, CSRF is enforced, friendly 404 |

The running site was also checked by script and in a headless browser at 1440px, 1280px and 390px. Every page reachable by link was opened as a visitor, the alumna, the school admin, the YIT admin and the super admin, on the website and in the phone layout: none failed. Signed in as the super admin, an institution and its admin were added and the new login worked; the school admin was refused a YIT registration and a YIT reunion; granting a privilege opened its page at once; suspending a login shut it out. Signing in with a mobile number typed five ways, registering with one, changing it on the Account page, and the redirect to Google with a test client (including the `https` return address behind a proxy) were checked the same way; a full sign-in through Google itself was not, because it needs a real Google client. The film gave way to the photographs, the phone size switch and the tour worked, and the AI helper answered in Hinglish with a link. No sideways scroll and no console errors.

## Security

- Passwords are BCrypt hashes; CSRF protection is on for every form; everything typed is escaped by Thymeleaf.
- `/super/**` needs the super admin role and `/admin/**` an admin role; each admin page also needs its privilege, and each record must belong to the admin's institution, or the answer is 403. Posting in office-only lists needs the Posts privilege; posting, replying and voting need a signed-in member.
- A mobile number is another way into the same account: numbers are kept in one form and no two accounts share one. With real SMS the code is six random digits, lasts five minutes, allows five tries, is kept only as a salted hash, works only in the browser that asked for it, and sending is rationed by number, by network address and across the site. The demo code `123456` has none of that safety and is for a demo only.
- The Fast2SMS key and the Google client secret are saved from the console into the database, never into the repository; they are not shown again and not written to the log.
- The installed app keeps only public files on the phone (the offline page, stylesheets, scripts, pictures). Pages are never kept, so a shared or lost phone holds no member data once the person has signed out.
- An institution's admin hands out logins only inside its own institution, and only downwards: member logins with the Members privilege, and (with Settings as well) desks that hold fewer privileges than its own. It cannot make a head of office or a platform login, and cannot replace the password of, or suspend, the platform team, a peer, itself or anyone in another institution. The rule is checked on the server on every request, from the database, and the institution is never read from the form.
- The super admin makes and manages every login. A password is shown once and stored only as a hash; the acting login and the last platform login cannot be suspended; every such action is in the activity log.
- A section switched off for an institution is refused by the server for its people, not only hidden from the menus.
- Google only confirms who a visitor is. The site signs them in as their own account, and only when Google has verified the email and the account is active; the super admin login is closed to it. A member who registers with Google gets a random password that nobody knows.
- A new or reset admin password is shown once and stored only as a hash. The console never changes a super admin's own login.
- Record forms take only a record's own fields: its id, its institution and the people it links to cannot be set from a request.
- The Google client secret is read the same way as the AI key and never reaches a page.
- The AI key is read on the server from a git-ignored file or an environment variable, sent to Google only in a request header, and never written to a page or a log. Questions are capped in length and number, and the endpoint needs the CSRF token.
- Members-only lists (chats, blood donors and others with contact details) are hidden from visitors.
- The CSV export guards against spreadsheet formula injection.
- The site can only be framed by itself; outside portfolio sites load in a sandboxed frame with no referrer.
- No real secrets are in the repository. The demo passwords above are placeholders with environment overrides.

## Before it is used for real

- Sending email (approval, replies) is not built; messages show on screen only.
- The mobile code is the demo code `123456`, and new people are let in at once. Before real members use it, open **Sign-in set-up** (`/super/signin`), save an SMS key, choose **Real SMS** (or **Off**) and untick **Let new people in at once**; or start the site with `APP_DEMO_OTP_ON_SCREEN=false` and `APP_DEMO_OPEN_JOIN=false`. Sending through Fast2SMS and Twilio follows their documentation and was not tried with a real account, and Google sign-in was checked up to the hand-over to Google only.
- A key or secret saved on Sign-in set-up lives in the database. On a host that rebuilds its disk on each deploy, the default file database loses it: use the PostgreSQL profile, or set `FAST2SMS_API_KEY`, `GOOGLE_CLIENT_ID` and `GOOGLE_CLIENT_SECRET` as environment variables as well.
- On a phone it is an installed web app. A Play Store or App Store listing needs a wrapper around the live site (for Android, a Trusted Web Activity), which is not built.
- No payment is taken: a pledge is a record with a `DEMO-` reference. Connect a real gateway behind `PaymentGateway`.
- Documents and photo albums link to files; uploading is not built.
- A question typed into the helper is sent to Google Gemini when a key is set; say so in your privacy notice, or leave the key out.
- The community pages (directory, jobs, mentors, tool boards) are one shared network. If each institution must see only its own, those lists need the same institution filter the admin desk has.
- A new admin's password is shown on screen for the super admin to pass on; sending it by email and forcing a change on first sign-in are not built.
- The opening film is a short 1080p clip from Wikimedia Commons; replace it with the institute's own film.
- The page loads Poppins from Google Fonts, and the app preview loads the two portfolio websites; both are outside requests.
- Host it behind HTTPS, set your own demo passwords or remove the demo accounts, and use the PostgreSQL profile.

## Project map and credits

```
src/main/java/org/institute/alumni/   config, web, service, domain, repository, seed
src/main/resources/templates/         layout, fragments (header, footer, reel, helper), pages, tools/, admin/, super/, error/
src/main/resources/static/            css/site.css, js/site.js, js/app.js, sw.js, offline.html, manifest.json, img/, video/
src/main/resources/application.yml    identity, portfolios, demo sign-ins, AI model, hero film, database, postgres profile
secrets.yml                           yours, not in the repository: the AI key, the Google client
src/test/                             fifteen test classes
Dockerfile, .dockerignore             the image the live demo runs
docs/                                 the banner and screenshots used on this page
```

All people, companies and figures on the site are invented, except the two alumni portfolio websites shown at their owners' request. The photographs and the opening film are from Wikimedia Commons and are used under their Creative Commons licences; authors and licences are in [CREDITS.md](CREDITS.md) and in the site footer.
