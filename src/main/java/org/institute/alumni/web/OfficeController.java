package org.institute.alumni.web;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.institute.alumni.config.Site;
import org.institute.alumni.config.ToolShelf;
import org.institute.alumni.domain.Alumnus;
import org.institute.alumni.domain.ToolEntry;
import org.institute.alumni.repository.AlumnusRepository;
import org.institute.alumni.repository.ChapterRepository;
import org.institute.alumni.repository.PledgeRepository;
import org.institute.alumni.repository.RsvpRepository;
import org.institute.alumni.repository.SiteFigureRepository;
import org.institute.alumni.repository.ToolEntryRepository;
import org.institute.alumni.service.InsightsService;
import org.institute.alumni.service.OfficeLog;
import org.institute.alumni.service.RegistrationService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** The office's own tools: reports, the export, what is waiting in the tools, the activity log, settings. */
@Controller
@RequestMapping("/admin")
public class OfficeController {

    private final InsightsService insights;
    private final AlumnusRepository alumni;
    private final ChapterRepository chapters;
    private final RsvpRepository rsvps;
    private final PledgeRepository pledges;
    private final ToolEntryRepository entries;
    private final SiteFigureRepository figures;
    private final RegistrationService registration;
    private final ToolShelf shelf;
    private final OfficeLog log;
    private final Site site;
    private final org.institute.alumni.config.Access access;

    public OfficeController(org.institute.alumni.config.Access access, InsightsService insights, AlumnusRepository alumni, ChapterRepository chapters, RsvpRepository rsvps,
            PledgeRepository pledges, ToolEntryRepository entries, SiteFigureRepository figures,
            RegistrationService registration, ToolShelf shelf, OfficeLog log, Site site) {
        this.insights = insights;
        this.alumni = alumni;
        this.chapters = chapters;
        this.rsvps = rsvps;
        this.pledges = pledges;
        this.entries = entries;
        this.figures = figures;
        this.registration = registration;
        this.shelf = shelf;
        this.log = log;
        this.site = site;
        this.access = access;
    }

    /** The approved members the signed-in admin looks after: their own institution, or everyone for the super admin. */
    private List<Alumnus> approvedInScope() {
        return access.scope().map(alumni::findByApprovedTrueAndInstitutionOrderByFullNameAsc)
                .orElseGet(alumni::findByApprovedTrueOrderByFullNameAsc);
    }

    @GetMapping("/insights")
    public String insights(Model model) {
        model.addAttribute("total", alumni.countByApprovedTrue());
        model.addAttribute("waiting", alumni.countByApprovedFalse());
        model.addAttribute("chapters", chapters.count());
        model.addAttribute("rsvps", rsvps.count());
        model.addAttribute("pledged", pledges.totalPledged());
        model.addAttribute("byProgramme", insights.byProgramme());
        model.addAttribute("byDecade", insights.byDecade());
        model.addAttribute("byCountry", insights.byCountry());
        model.addAttribute("byCity", insights.byCity());
        model.addAttribute("byEmployer", insights.byEmployer());
        model.addAttribute("completeness", insights.completeness());
        return "admin/insights";
    }

    /** The whole approved directory as a spreadsheet file. Every download is written to the activity log. */
    @GetMapping("/export/alumni.csv")
    public ResponseEntity<byte[]> export() {
        StringBuilder csv = new StringBuilder("\uFEFF");
        csv.append("Name,Institution,Programme,Batch,Roll number,Role,Employer,City,Country,Email,Phone\r\n");
        List<Alumnus> all = approvedInScope();
        for (Alumnus a : all) {
            csv.append(String.join(",", cell(a.getFullName()), cell(a.getInstitution() == null ? "" : a.getInstitution().getShortName()), cell(a.getProgramme().getCode()),
                    cell(String.valueOf(a.getBatch().getYear())), cell(a.getRollNumber()), cell(a.getRoleTitle()),
                    cell(a.getCompany()), cell(a.getCity()), cell(a.getCountry()), cell(a.getEmail()), cell(a.getPhone())));
            csv.append("\r\n");
        }
        log.record("Exported the directory", all.size() + " records as a CSV file");
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"alumni.csv\"")
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(csv.toString().getBytes(StandardCharsets.UTF_8));
    }

    /** Quotes a value, and stops a spreadsheet from running one that starts like a formula. */
    static String cell(String value) {
        String v = value == null ? "" : value;
        if (!v.isEmpty() && "=+-@\t\r".indexOf(v.charAt(0)) >= 0) {
            v = "'" + v;
        }
        return "\"" + v.replace("\"", "\"\"") + "\"";
    }

    @PostMapping("/registrations/approve-all")
    public String approveAll(RedirectAttributes redirect) {
        List<Alumnus> waiting = access.scope().map(alumni::findByApprovedFalseAndInstitutionOrderByCreatedAtDesc)
                .orElseGet(alumni::findByApprovedFalseOrderByCreatedAtDesc);
        waiting.forEach(a -> registration.approve(a.getId()));
        if (!waiting.isEmpty()) {
            log.record("Approved every waiting registration", waiting.size() + " in one go");
        }
        redirect.addFlashAttribute("notice", waiting.isEmpty() ? "Nothing was waiting."
                : waiting.size() + " registrations approved. Those members can now sign in.");
        return "redirect:/admin";
    }

    @GetMapping("/tools")
    public String tools(Model model) {
        Map<String, Long> counts = new LinkedHashMap<>();
        for (Object[] row : entries.countsByTool()) {
            counts.put((String) row[0], ((Number) row[1]).longValue());
        }
        List<ToolEntry> waiting = new ArrayList<>(entries.findByApprovedFalseOrderByCreatedAtAsc().stream().filter(e -> covers(e.getAuthor())).toList());
        model.addAttribute("waiting", waiting);
        model.addAttribute("counts", counts);
        return "admin/tools";
    }

    private boolean covers(Alumnus author) {
        return access.isSuper() || (author != null && access.covers(author));
    }

    private ToolEntry entryInScope(Long id) {
        ToolEntry entry = entries.findById(id)
                .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND));
        if (!covers(entry.getAuthor())) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.FORBIDDEN);
        }
        return entry;
    }

    @PostMapping("/tools/{id}/approve")
    public String approveEntry(@PathVariable("id") Long id, RedirectAttributes redirect) {
        ToolEntry entry = entryInScope(id);
        entry.setApproved(true);
        entries.save(entry);
        log.record("Published in " + toolName(entry), entry.getTitle());
        redirect.addFlashAttribute("notice", "Published.");
        return "redirect:/admin/tools";
    }

    @PostMapping("/tools/{id}/remove")
    public String removeEntry(@PathVariable("id") Long id, RedirectAttributes redirect) {
        ToolEntry entry = entryInScope(id);
        entries.delete(entry);
        log.record("Removed from " + toolName(entry), entry.getTitle());
        redirect.addFlashAttribute("notice", "Removed.");
        return "redirect:/admin/tools";
    }

    private String toolName(ToolEntry entry) {
        return shelf.find(entry.getTool()).map(tool -> tool.name).orElse(entry.getTool());
    }

    @GetMapping("/log")
    public String log(Model model) {
        model.addAttribute("lines", log.latest());
        return "admin/log";
    }

    @GetMapping("/settings")
    public String settings(Model model) {
        model.addAttribute("accent", site.getAccent());
        model.addAttribute("figures", figures.findAllByOrderBySortOrderAsc());
        return "admin/settings";
    }
}
