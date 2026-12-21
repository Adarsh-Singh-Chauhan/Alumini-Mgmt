package org.institute.alumni.web;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/** The short user guide and feature list. */
@Controller
public class GuideController {

    @GetMapping("/guide")
    public String guide() {
        return "guide";
    }
}
