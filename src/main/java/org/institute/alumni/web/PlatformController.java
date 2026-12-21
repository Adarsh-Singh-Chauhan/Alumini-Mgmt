package org.institute.alumni.web;

import org.institute.alumni.config.ToolShelf;
import org.institute.alumni.repository.AlumnusRepository;
import org.institute.alumni.repository.ChapterRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/** One page that says what the platform is, who it is for and how a record moves through it. */
@Controller
public class PlatformController {

    private final AlumnusRepository alumni;
    private final ChapterRepository chapters;
    private final ToolShelf shelf;

    public PlatformController(AlumnusRepository alumni, ChapterRepository chapters, ToolShelf shelf) {
        this.shelf = shelf;
        this.alumni = alumni;
        this.chapters = chapters;
    }

    @GetMapping("/platform")
    public String platform(Model model) {
        model.addAttribute("records", alumni.countByApprovedTrue());
        model.addAttribute("chapters", chapters.count());
        model.addAttribute("toolCount", shelf.getCount());
        return "platform";
    }

    /** The phone demo: the site running in a drawn phone that plays through its screens by itself. */
    @GetMapping("/phone")
    public String phone(Model model) {
        model.addAttribute("toolCount", shelf.getCount());
        return "phone";
    }
}
