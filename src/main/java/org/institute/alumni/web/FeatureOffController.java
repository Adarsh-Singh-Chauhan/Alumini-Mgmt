package org.institute.alumni.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.institute.alumni.config.Access;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;

/** The page a section answers with when the platform team has switched it off for the visitor's institution. */
@Controller
public class FeatureOffController {

    private final Access access;

    public FeatureOffController(Access access) {
        this.access = access;
    }

    @RequestMapping("/not-switched-on")
    public String off(HttpServletRequest request, HttpServletResponse response, Model model) {
        Object name = request.getAttribute("offFeature");
        if (name == null) {
            return "redirect:/tools";
        }
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        model.addAttribute("feature", name);
        model.addAttribute("institution", access.mine().map(i -> i.getName()).orElse("your institution"));
        return "feature-off";
    }
}
