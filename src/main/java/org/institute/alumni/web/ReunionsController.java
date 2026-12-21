package org.institute.alumni.web;

import jakarta.validation.Valid;
import org.institute.alumni.domain.Alumnus;
import org.institute.alumni.domain.Reunion;
import org.institute.alumni.repository.ReunionRepository;
import org.institute.alumni.repository.RsvpRepository;
import org.institute.alumni.service.ReunionService;
import org.institute.alumni.service.RsvpForm;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class ReunionsController {

    private final ReunionRepository reunions;
    private final RsvpRepository rsvps;
    private final ReunionService service;
    private final CurrentAlumnus current;

    public ReunionsController(ReunionRepository reunions, RsvpRepository rsvps, ReunionService service, CurrentAlumnus current) {
        this.reunions = reunions;
        this.rsvps = rsvps;
        this.service = service;
        this.current = current;
    }

    @GetMapping("/reunions")
    public String list(Model model) {
        model.addAttribute("upcoming", service.upcoming());
        model.addAttribute("past", service.past());
        return "reunions";
    }

    private Reunion find(String slug) {
        return reunions.findBySlug(slug).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private void fill(Model model, Reunion reunion) {
        model.addAttribute("reunion", reunion);
        model.addAttribute("open", service.isOpen(reunion));
        model.addAttribute("attending", rsvps.countByReunionAndAttendingTrue(reunion));
    }

    @GetMapping("/reunions/{slug}")
    public String reunion(@PathVariable("slug") String slug, Model model) {
        Reunion reunion = find(slug);
        fill(model, reunion);
        if (!model.containsAttribute("rsvpForm")) {
            RsvpForm form = new RsvpForm();
            current.get().ifPresent(a -> {
                form.setName(a.getFullName());
                form.setEmail(a.getEmail());
            });
            model.addAttribute("rsvpForm", form);
        }
        return "reunion";
    }

    @PostMapping("/reunions/{slug}/rsvp")
    public String rsvp(@PathVariable("slug") String slug, @Valid @ModelAttribute("rsvpForm") RsvpForm form,
            BindingResult errors, Model model, RedirectAttributes redirect) {
        Reunion reunion = find(slug);
        if (!service.isOpen(reunion)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "This reunion is over");
        }
        if (errors.hasErrors()) {
            fill(model, reunion);
            return "reunion";
        }
        Alumnus alumnus = current.get().orElse(null);
        service.rsvp(reunion, form, alumnus);
        redirect.addFlashAttribute("notice", form.isAttending()
                ? "You are on the list. We will write to " + form.getEmail().trim() + " with the programme."
                : "Thank you for telling us. You will be missed.");
        return "redirect:/reunions/" + reunion.getSlug() + "#rsvp";
    }
}
