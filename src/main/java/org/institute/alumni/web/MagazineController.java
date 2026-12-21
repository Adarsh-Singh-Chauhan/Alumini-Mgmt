package org.institute.alumni.web;

import org.institute.alumni.repository.MagazineIssueRepository;
import org.institute.alumni.repository.PersonOnTheMoveRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class MagazineController {

    private final MagazineIssueRepository issues;
    private final PersonOnTheMoveRepository people;

    public MagazineController(MagazineIssueRepository issues, PersonOnTheMoveRepository people) {
        this.issues = issues;
        this.people = people;
    }

    @GetMapping("/magazine")
    public String magazine(Model model) {
        model.addAttribute("issues", issues.findAllByOrderByPublishedOnDesc());
        model.addAttribute("people", people.findByPublishedTrueOrderByPostedOnDescIdAsc());
        return "magazine";
    }
}
