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

    @org.springframework.beans.factory.annotation.Autowired
    private org.institute.alumni.service.CustomFields extras;

    @org.springframework.beans.factory.annotation.Autowired
    private org.institute.alumni.config.Access access;
    @org.springframework.beans.factory.annotation.Autowired
    private CurrentAlumnus currentAlumnus;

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
        boolean signedIn = access.account().isPresent();
        boolean own = currentAlumnus.get().map(me -> me.getId().equals(a.getId())).orElse(false);
        model.addAttribute("extras", signedIn ? extras.shown(a, own || (access.isAdmin() && access.covers(a))) : java.util.List.of());
        model.addAttribute("notes", notes.findByAuthorAndApprovedTrueOrderByCreatedAtDesc(a));
        return "profile";
    }
}
