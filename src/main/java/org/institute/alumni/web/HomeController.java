package org.institute.alumni.web;

import java.util.List;
import org.institute.alumni.domain.Reunion;
import org.institute.alumni.repository.ClassNoteRepository;
import org.institute.alumni.repository.FundRepository;
import org.institute.alumni.repository.PersonOnTheMoveRepository;
import org.institute.alumni.repository.SiteFigureRepository;
import org.institute.alumni.service.ChapterService;
import org.institute.alumni.service.NewsDesk;
import org.institute.alumni.service.ReunionService;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;

@Controller
public class HomeController {

    private final SiteFigureRepository figures;
    private final ClassNoteRepository notes;
    private final PersonOnTheMoveRepository people;
    private final ReunionService reunions;
    private final ChapterService chapters;
    private final FundRepository funds;
    private final NewsDesk news;

    public HomeController(SiteFigureRepository figures, ClassNoteRepository notes, PersonOnTheMoveRepository people,
            ReunionService reunions, ChapterService chapters, FundRepository funds,
            NewsDesk news) {
        this.figures = figures;
        this.notes = notes;
        this.people = people;
        this.reunions = reunions;
        this.chapters = chapters;
        this.funds = funds;
        this.news = news;
    }

    @GetMapping("/")
    public String home(Model model) {
        List<Reunion> tiles = reunions.forHome();
        model.addAttribute("figures", figures.findAllByOrderBySortOrderAsc());
        model.addAttribute("notes", notes.findByFeaturedTrueAndApprovedTrueOrderByBatch_YearAsc());
        model.addAttribute("people", people.findTop3ByPublishedTrueOrderByPostedOnDescIdAsc());
        model.addAttribute("reunions", tiles);
        model.addAttribute("heroReunion", tiles.isEmpty() ? null : tiles.get(0));
        model.addAttribute("india", chapters.rows(false, 6));
        model.addAttribute("abroad", chapters.rows(true, 6));
        model.addAttribute("fund", funds.findFirstByFeaturedTrue().orElse(null));
        // The news: the latest stories with a photograph, and a few figures as they stand now.
        model.addAttribute("news", news.feed());
        return "home";
    }

    /** The same news as data. The home page asks for it every minute, so a new story shows without a reload. */
    @GetMapping(value = "/news/latest.json", produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public ResponseEntity<NewsDesk.Feed> latest() {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(news.feed());
    }
}
