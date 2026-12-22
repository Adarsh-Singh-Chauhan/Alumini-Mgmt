package org.institute.alumni.web;

import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import org.institute.alumni.config.Formats;
import org.institute.alumni.domain.Chapter;
import org.institute.alumni.domain.ChapterMeet;
import org.institute.alumni.domain.Fund;
import org.institute.alumni.domain.MagazineIssue;
import org.institute.alumni.domain.PersonOnTheMove;
import org.institute.alumni.domain.Reunion;
import org.institute.alumni.domain.SiteFigure;
import org.institute.alumni.repository.ChapterMeetRepository;
import org.institute.alumni.repository.ChapterRepository;
import org.institute.alumni.repository.FundRepository;
import org.institute.alumni.repository.MagazineIssueRepository;
import org.institute.alumni.repository.PersonOnTheMoveRepository;
import org.institute.alumni.repository.ReunionRepository;
import org.institute.alumni.repository.SiteFigureRepository;
import org.institute.alumni.service.ChapterService;
import org.institute.alumni.service.Slugs;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/admin/reunions")
class ReunionAdmin extends AdminCrud<Reunion> {

    private final ReunionRepository repo;
    private final Formats fmt;

    ReunionAdmin(ReunionRepository repo, Formats fmt) {
        this.repo = repo;
        this.fmt = fmt;
    }

    @Override protected JpaRepository<Reunion, Long> repo() { return repo; }
    @Override protected Reunion blank() { return new Reunion(); }
    @Override protected String slug() { return "reunions"; }
    @Override protected String title() { return "Reunions"; }

    @Override
    protected Row row(Reunion r) {
        return new Row(r.getId(), r.getTitle(), fmt.day(r.getStartDate()) + " \u00B7 " + r.getPlace());
    }

    @Override
    protected void beforeSave(Reunion r) {
        if (r.getSlug() == null || r.getSlug().isBlank()) {
            String base = Slugs.of(r.getTitle());
            r.setSlug(repo.findBySlug(base).isPresent() ? base + "-" + r.getStartDate().getYear() : base);
        }
    }
}

@Controller
@RequestMapping("/admin/chapters")
class ChapterAdmin extends AdminCrud<Chapter> {

    private final ChapterRepository repo;
    private final ChapterMeetRepository meets;
    private final ChapterService service;
    private final Formats fmt;

    ChapterAdmin(ChapterRepository repo, ChapterMeetRepository meets, ChapterService service, Formats fmt) {
        this.repo = repo;
        this.meets = meets;
        this.service = service;
        this.fmt = fmt;
    }

    @Override protected JpaRepository<Chapter, Long> repo() { return repo; }
    @Override protected Chapter blank() { return new Chapter(); }
    @Override protected String slug() { return "chapters"; }
    @Override protected String title() { return "Chapters"; }

    @Override
    protected Row row(Chapter c) {
        return new Row(c.getId(), c.getName(), fmt.group(c.getMembers()) + " members \u00B7 " + (c.isAbroad() ? "Abroad" : "India"));
    }

    @Override
    protected void beforeSave(Chapter c) {
        if (c.getSlug() == null || c.getSlug().isBlank()) {
            String base = Slugs.of(c.getName());
            c.setSlug(repo.findBySlug(base).isPresent() ? base + "-" + System.currentTimeMillis() % 1000 : base);
        }
    }

    @Override
    protected void decorate(Model model, Chapter c) {
        model.addAttribute("meet", c.getId() == null ? null : service.nextMeet(c));
    }

    /** The form carries the next meet as two plain fields; a filled-in date adds or moves it. */
    @Override
    protected void afterSave(Chapter c, HttpServletRequest request) {
        String when = request.getParameter("meetAt");
        String venue = request.getParameter("meetVenue");
        if (when == null || when.isBlank()) {
            return;
        }
        LocalDateTime startsAt;
        try {
            startsAt = LocalDateTime.parse(when);
        } catch (DateTimeParseException e) {
            return;
        }
        ChapterMeet meet = service.nextMeet(c);
        if (meet == null || meet.getStartsAt().isBefore(LocalDateTime.now())) {
            meet = new ChapterMeet();
            meet.setChapter(c);
        }
        meet.setStartsAt(startsAt);
        meet.setVenue(venue == null || venue.isBlank() ? c.getCity() : venue.trim());
        meets.save(meet);
    }
}

@Controller
@RequestMapping("/admin/funds")
class FundAdmin extends AdminCrud<Fund> {

    private final FundRepository repo;
    private final Formats fmt;

    FundAdmin(FundRepository repo, Formats fmt) {
        this.repo = repo;
        this.fmt = fmt;
    }

    @Override protected JpaRepository<Fund, Long> repo() { return repo; }
    @Override protected Fund blank() { return new Fund(); }
    @Override protected String slug() { return "funds"; }
    @Override protected String title() { return "Funds"; }

    @Override
    protected Row row(Fund f) {
        return new Row(f.getId(), f.getName(), fmt.crore(f.getRaisedRupees()) + " of " + fmt.crore(f.getGoalRupees()));
    }

    @Override
    protected void beforeSave(Fund f) {
        if (f.getSlug() == null || f.getSlug().isBlank()) {
            String base = Slugs.of(f.getName());
            f.setSlug(repo.findBySlug(base).isPresent() ? base + "-" + System.currentTimeMillis() % 1000 : base);
        }
    }
}

@Controller
@RequestMapping("/admin/issues")
class IssueAdmin extends AdminCrud<MagazineIssue> {

    private final MagazineIssueRepository repo;
    private final Formats fmt;

    IssueAdmin(MagazineIssueRepository repo, Formats fmt) {
        this.repo = repo;
        this.fmt = fmt;
    }

    @Override protected JpaRepository<MagazineIssue, Long> repo() { return repo; }
    @Override protected MagazineIssue blank() { return new MagazineIssue(); }
    @Override protected String slug() { return "issues"; }
    @Override protected String title() { return "Magazine issues"; }

    @Override
    protected Row row(MagazineIssue i) {
        return new Row(i.getId(), i.getTitle(), i.getSeason() + " \u00B7 " + fmt.day(i.getPublishedOn()));
    }

    @Override
    protected void beforeSave(MagazineIssue i) {
        if (i.getSlug() == null || i.getSlug().isBlank()) {
            i.setSlug(Slugs.of(i.getTitle()) + "-" + i.getPublishedOn());
        }
    }
}

@Controller
@RequestMapping("/admin/people")
class PeopleAdmin extends AdminCrud<PersonOnTheMove> {

    private final PersonOnTheMoveRepository repo;

    PeopleAdmin(PersonOnTheMoveRepository repo) {
        this.repo = repo;
    }

    @Override protected JpaRepository<PersonOnTheMove, Long> repo() { return repo; }
    @Override protected PersonOnTheMove blank() { return new PersonOnTheMove(); }
    @Override protected String slug() { return "people"; }
    @Override protected String title() { return "People on the move"; }

    @Override
    protected Row row(PersonOnTheMove p) {
        return new Row(p.getId(), p.getName(), p.getNews());
    }
}

@Controller
@RequestMapping("/admin/figures")
class FigureAdmin extends AdminCrud<SiteFigure> {

    private final SiteFigureRepository repo;
    private final Formats fmt;

    FigureAdmin(SiteFigureRepository repo, Formats fmt) {
        this.repo = repo;
        this.fmt = fmt;
    }

    @Override protected JpaRepository<SiteFigure, Long> repo() { return repo; }
    @Override protected SiteFigure blank() { return new SiteFigure(); }
    @Override protected String slug() { return "figures"; }
    @Override protected boolean platformWide() { return true; }
    @Override protected String title() { return "Home page figures"; }

    @Override
    protected Row row(SiteFigure f) {
        return new Row(f.getId(), fmt.group(f.getAmount()), f.getLabel());
    }

    @Override
    protected void beforeSave(SiteFigure f) {
        if (f.getFigKey() == null || f.getFigKey().isBlank()) {
            f.setFigKey(Slugs.of(f.getLabel()) + "-" + System.currentTimeMillis() % 100000);
        }
    }
}

