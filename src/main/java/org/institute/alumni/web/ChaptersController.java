package org.institute.alumni.web;

import org.institute.alumni.domain.Chapter;
import org.institute.alumni.repository.AlumnusRepository;
import org.institute.alumni.repository.ChapterRepository;
import org.institute.alumni.service.ChapterService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.server.ResponseStatusException;

@Controller
public class ChaptersController {

    private final ChapterRepository chapters;
    private final ChapterService service;
    private final AlumnusRepository alumni;

    public ChaptersController(ChapterRepository chapters, ChapterService service, AlumnusRepository alumni) {
        this.chapters = chapters;
        this.service = service;
        this.alumni = alumni;
    }

    @GetMapping("/chapters")
    public String list(Model model) {
        model.addAttribute("india", service.rows(false, 0));
        model.addAttribute("abroad", service.rows(true, 0));
        return "chapters";
    }

    @GetMapping("/chapters/{slug}")
    public String chapter(@PathVariable("slug") String slug, Model model) {
        Chapter chapter = chapters.findBySlug(slug).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        model.addAttribute("chapter", chapter);
        model.addAttribute("meet", service.nextMeet(chapter));
        model.addAttribute("members", alumni.findByChapters_IdAndApprovedTrueOrderByFullNameAsc(chapter.getId()));
        return "chapter";
    }
}
