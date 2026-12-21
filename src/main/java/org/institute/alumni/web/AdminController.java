package org.institute.alumni.web;

import org.institute.alumni.domain.ClassNote;
import org.institute.alumni.repository.AlumnusRepository;
import org.institute.alumni.repository.ChapterRepository;
import org.institute.alumni.repository.ClassNoteRepository;
import org.institute.alumni.repository.FundRepository;
import org.institute.alumni.repository.PledgeRepository;
import org.institute.alumni.repository.ReunionRepository;
import org.institute.alumni.repository.RsvpRepository;
import org.institute.alumni.repository.ToolEntryRepository;
import org.institute.alumni.service.OfficeLog;
import org.institute.alumni.service.RegistrationService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** The alumni office's desk: what is waiting, and a few counts. */
@Controller
@RequestMapping("/admin")
public class AdminController {

    private final AlumnusRepository alumni;
    private final ClassNoteRepository notes;
    private final RegistrationService registration;
    private final ReunionRepository reunions;
    private final ChapterRepository chapters;
    private final FundRepository funds;
    private final RsvpRepository rsvps;
    private final PledgeRepository pledges;
    private final ToolEntryRepository toolEntries;
    private final OfficeLog log;

    public AdminController(AlumnusRepository alumni, ClassNoteRepository notes, RegistrationService registration,
            ReunionRepository reunions, ChapterRepository chapters, FundRepository funds, RsvpRepository rsvps,
            PledgeRepository pledges, ToolEntryRepository toolEntries, OfficeLog log) {
        this.alumni = alumni;
        this.notes = notes;
        this.registration = registration;
        this.reunions = reunions;
        this.chapters = chapters;
        this.funds = funds;
        this.rsvps = rsvps;
        this.pledges = pledges;
        this.toolEntries = toolEntries;
        this.log = log;
    }

    @GetMapping
    public String dashboard(Model model) {
        model.addAttribute("pendingAlumni", alumni.findByApprovedFalseOrderByCreatedAtDesc());
        model.addAttribute("pendingNotes", notes.findByApprovedFalseOrderByCreatedAtAsc());
        model.addAttribute("countAlumni", alumni.countByApprovedTrue());
        model.addAttribute("countChapters", chapters.count());
        model.addAttribute("countReunions", reunions.count());
        model.addAttribute("countFunds", funds.count());
        model.addAttribute("countRsvps", rsvps.count());
        model.addAttribute("countPledges", pledges.count());
        model.addAttribute("totalPledged", pledges.totalPledged());
        model.addAttribute("toolsWaiting", toolEntries.countByApprovedFalse());
        return "admin/dashboard";
    }

    @PostMapping("/registrations/{id}/approve")
    public String approve(@PathVariable("id") Long id, RedirectAttributes redirect) {
        String who = alumni.findById(id).map(a -> a.getFullName()).orElse("");
        registration.approve(id);
        log.record("Approved a registration", who);
        redirect.addFlashAttribute("notice", "Registration approved. The member can now sign in.");
        return "redirect:/admin";
    }

    @PostMapping("/registrations/{id}/reject")
    public String reject(@PathVariable("id") Long id, RedirectAttributes redirect) {
        String who = alumni.findById(id).map(a -> a.getFullName()).orElse("");
        registration.reject(id);
        log.record("Turned away a registration", who);
        redirect.addFlashAttribute("notice", "Registration turned away and removed.");
        return "redirect:/admin";
    }

    @PostMapping("/notes/{id}/approve")
    public String approveNote(@PathVariable("id") Long id, RedirectAttributes redirect) {
        ClassNote note = notes.findById(id).orElseThrow();
        note.setApproved(true);
        notes.save(note);
        log.record("Published a class note", "Class of " + note.getBatch().getYear());
        redirect.addFlashAttribute("notice", "Class note published.");
        return "redirect:/admin";
    }

    @PostMapping("/notes/{id}/reject")
    public String rejectNote(@PathVariable("id") Long id, RedirectAttributes redirect) {
        notes.deleteById(id);
        log.record("Removed a class note", "");
        redirect.addFlashAttribute("notice", "Class note removed.");
        return "redirect:/admin";
    }
}
