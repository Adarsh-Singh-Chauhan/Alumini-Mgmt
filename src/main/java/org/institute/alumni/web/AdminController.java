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

    @org.springframework.beans.factory.annotation.Autowired
    private org.institute.alumni.service.CustomFields extras;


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
    private final org.institute.alumni.config.Access access;

    public AdminController(org.institute.alumni.config.Access access, AlumnusRepository alumni, ClassNoteRepository notes, RegistrationService registration,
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
        this.access = access;
    }

    /** An admin acts only on their own institution's members; the super admin on anyone's. */
    private void mustCover(Long alumnusId) {
        org.institute.alumni.domain.Alumnus a = alumni.findById(alumnusId)
                .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND));
        if (!access.covers(a)) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.FORBIDDEN);
        }
    }

    /** A post or note is read by its author's own office; one with no author, by the super admin only. */
    private boolean covers(org.institute.alumni.domain.Alumnus author) {
        return access.isSuper() || (author != null && access.covers(author));
    }

    private boolean ours(org.institute.alumni.domain.Institution institution) {
        return institution != null && access.scope().map(i -> i.getId().equals(institution.getId())).orElse(false);
    }

    private ClassNote noteInScope(Long id) {
        ClassNote note = notes.findById(id)
                .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND));
        if (!covers(note.getAuthor())) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.FORBIDDEN);
        }
        return note;
    }

    @org.springframework.beans.factory.annotation.Autowired
    private org.institute.alumni.service.InsightsService insights;

    @GetMapping
    public String dashboard(Model model) {
        // The dashboard charts are part of Reports: an admin without that privilege gets the desk without them.
        if (access.can("REPORTS")) {
            model.addAttribute("report", insights.report(access.scope().orElse(null)));
        }
        java.util.List<org.institute.alumni.domain.Alumnus> waiting = access.scope().map(alumni::findByApprovedFalseAndInstitutionOrderByCreatedAtDesc)
                .orElseGet(alumni::findByApprovedFalseOrderByCreatedAtDesc);
        model.addAttribute("pendingAlumni", waiting);
        // What each of them answered to their institution's own questions.
        model.addAttribute("extras", extras.shownFor(waiting));
        model.addAttribute("scopeName", access.institutionName());
        model.addAttribute("pendingNotes", notes.findByApprovedFalseOrderByCreatedAtAsc().stream().filter(n -> covers(n.getAuthor())).toList());
        model.addAttribute("countAlumni", access.scope().map(alumni::countByApprovedTrueAndInstitution).orElseGet(alumni::countByApprovedTrue));
        model.addAttribute("countChapters", chapters.count());
        model.addAttribute("countReunions", reunions.count());
        model.addAttribute("countFunds", funds.count());
        if (access.isSuper()) {
            model.addAttribute("countRsvps", rsvps.count());
            model.addAttribute("countPledges", pledges.count());
            model.addAttribute("totalPledged", pledges.totalPledged());
        } else {
            var mine = pledges.findAll().stream().filter(p -> ours(p.getFund().getInstitution())).toList();
            model.addAttribute("countRsvps", rsvps.findAll().stream().filter(r -> ours(r.getReunion().getInstitution())).count());
            model.addAttribute("countPledges", mine.size());
            model.addAttribute("totalPledged", mine.stream().mapToLong(p -> p.getAmountRupees()).sum());
        }
        model.addAttribute("toolsWaiting", toolEntries.findByApprovedFalseOrderByCreatedAtAsc().stream().filter(e -> covers(e.getAuthor())).count());
        return "admin/dashboard";
    }

    @PostMapping("/registrations/{id}/approve")
    public String approve(@PathVariable("id") Long id, RedirectAttributes redirect) {
        mustCover(id);
        String who = alumni.findById(id).map(a -> a.getFullName()).orElse("");
        registration.approve(id);
        log.record("Approved a registration", who);
        redirect.addFlashAttribute("notice", "Registration approved. The member can now sign in.");
        return "redirect:/admin";
    }

    @PostMapping("/registrations/{id}/reject")
    public String reject(@PathVariable("id") Long id, RedirectAttributes redirect) {
        mustCover(id);
        String who = alumni.findById(id).map(a -> a.getFullName()).orElse("");
        registration.reject(id);
        log.record("Turned away a registration", who);
        redirect.addFlashAttribute("notice", "Registration turned away and removed.");
        return "redirect:/admin";
    }

    @PostMapping("/notes/{id}/approve")
    public String approveNote(@PathVariable("id") Long id, RedirectAttributes redirect) {
        ClassNote note = noteInScope(id);
        note.setApproved(true);
        notes.save(note);
        log.record("Published a class note", "Class of " + note.getBatch().getYear());
        redirect.addFlashAttribute("notice", "Class note published.");
        return "redirect:/admin";
    }

    @PostMapping("/notes/{id}/reject")
    public String rejectNote(@PathVariable("id") Long id, RedirectAttributes redirect) {
        notes.delete(noteInScope(id));
        log.record("Removed a class note", "");
        redirect.addFlashAttribute("notice", "Class note removed.");
        return "redirect:/admin";
    }
}
