package org.institute.alumni.web;

import org.institute.alumni.config.Site;
import org.institute.alumni.domain.Alumnus;
import org.institute.alumni.repository.AlumnusRepository;
import org.institute.alumni.repository.ClassNoteRepository;
import org.institute.alumni.repository.ProgrammeRepository;
import org.institute.alumni.service.DirectoryQuery;
import org.institute.alumni.service.DirectoryService;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;

@Controller
public class DirectoryController {

    private final DirectoryService directory;
    private final AlumnusRepository alumni;
    private final ProgrammeRepository programmes;
    private final ClassNoteRepository notes;
    private final Site site;

    public DirectoryController(DirectoryService directory, AlumnusRepository alumni, ProgrammeRepository programmes,
            ClassNoteRepository notes, Site site) {
        this.directory = directory;
        this.alumni = alumni;
        this.programmes = programmes;
        this.notes = notes;
        this.site = site;
    }

    @GetMapping("/directory")
    public String directory(@ModelAttribute("q") DirectoryQuery q,
            @RequestParam(name = "page", defaultValue = "1") int page, Model model) {
        Page<Alumnus> results = directory.search(q, site.isSignedIn(), page);
        model.addAttribute("results", results);
        model.addAttribute("pageNumber", results.getNumber() + 1);
        model.addAttribute("qs", q.toQueryString());
        model.addAttribute("programmes", programmes.findAllByOrderByCodeAsc());
        model.addAttribute("countries", alumni.distinctCountries());
        return "directory";
    }

    @GetMapping("/alumni/{id}")
    public String profile(@PathVariable("id") Long id, Model model) {
        Alumnus a = alumni.findById(id).filter(found -> found.isApproved())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        model.addAttribute("a", a);
        model.addAttribute("notes", notes.findByAuthorAndApprovedTrueOrderByCreatedAtDesc(a));
        return "profile";
    }
}
