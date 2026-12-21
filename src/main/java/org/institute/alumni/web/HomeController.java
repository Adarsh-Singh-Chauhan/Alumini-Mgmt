package org.institute.alumni.web;

import java.util.List;
import org.institute.alumni.domain.Reunion;
import org.institute.alumni.repository.ClassNoteRepository;
import org.institute.alumni.repository.FundRepository;
import org.institute.alumni.repository.PersonOnTheMoveRepository;
import org.institute.alumni.repository.SiteFigureRepository;
import org.institute.alumni.repository.ToolEntryRepository;
import org.institute.alumni.service.ChapterService;
import org.institute.alumni.service.ReunionService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {

    private final SiteFigureRepository figures;
    private final ClassNoteRepository notes;
    private final PersonOnTheMoveRepository people;
    private final ReunionService reunions;
    private final ChapterService chapters;
    private final FundRepository funds;
    private final ToolEntryRepository toolEntries;

    public HomeController(SiteFigureRepository figures, ClassNoteRepository notes, PersonOnTheMoveRepository people,
            ReunionService reunions, ChapterService chapters, FundRepository funds,
            ToolEntryRepository toolEntries) {
        this.figures = figures;
        this.notes = notes;
        this.people = people;
        this.reunions = reunions;
        this.chapters = chapters;
        this.funds = funds;
        this.toolEntries = toolEntries;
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
        // The spotlight: the latest milestones that carry a photograph.
        model.addAttribute("spotlight", toolEntries.findByToolAndApprovedTrueOrderByCreatedAtDescIdDesc("milestones").stream()
                .filter(entry -> entry.getPhoto() != null).limit(9).toList());
        return "home";
    }
}
