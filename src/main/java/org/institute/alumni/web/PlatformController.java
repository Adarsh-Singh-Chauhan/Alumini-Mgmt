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

    /**
     * The app preview: this site, live, in a phone frame the visitor can resize, with a code to scan.
     * When the page is opened on this computer (localhost), the code carries the computer's address on the
     * local network instead, so a phone on the same Wi-Fi can open it.
     */
    @GetMapping("/phone")
    public String phone(Model model, jakarta.servlet.http.HttpServletRequest request) {
        model.addAttribute("toolCount", shelf.getCount());
        String open = org.institute.alumni.config.QrCodes.reachableAddress(request) + request.getContextPath() + "/";
        model.addAttribute("openAddress", open);
        model.addAttribute("qr", org.institute.alumni.config.QrCodes.svgPath(open));
        return "phone";
    }
}
