package org.institute.alumni.web;

import jakarta.validation.Valid;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.institute.alumni.config.AccountPrincipal;
import org.institute.alumni.config.Site;
import org.institute.alumni.config.ToolShelf;
import org.institute.alumni.config.ToolShelf.Tool;
import org.institute.alumni.domain.Alumnus;
import org.institute.alumni.domain.ToolEntry;
import org.institute.alumni.domain.ToolOption;
import org.institute.alumni.domain.ToolReply;
import org.institute.alumni.domain.ToolVote;
import org.institute.alumni.repository.AlumnusRepository;
import org.institute.alumni.repository.PledgeRepository;
import org.institute.alumni.repository.ToolEntryRepository;
import org.institute.alumni.repository.ToolVoteRepository;
import org.institute.alumni.service.OfficeLog;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/**
 * The tool shelf and the boards behind it. One page and one set of rules serves every board;
 * what differs between tools is described in {@link ToolShelf}.
 */
@Controller
@RequestMapping("/tools")
public class ToolsController {

    private final ToolShelf shelf;
    private final ToolEntryRepository entries;
    private final ToolVoteRepository votes;
    private final CurrentAlumnus current;
    private final Site site;
    private final AlumnusRepository alumni;
    private final PledgeRepository pledges;
    private final OfficeLog log;
    /** The home page news is read again at once when a story is added. */
    @org.springframework.beans.factory.annotation.Autowired
    private org.institute.alumni.service.NewsDesk news;

    public ToolsController(ToolShelf shelf, ToolEntryRepository entries, ToolVoteRepository votes, CurrentAlumnus current,
            Site site, AlumnusRepository alumni, PledgeRepository pledges, OfficeLog log) {
        this.shelf = shelf;
        this.entries = entries;
        this.votes = votes;
        this.current = current;
        this.site = site;
        this.alumni = alumni;
        this.pledges = pledges;
        this.log = log;
    }

    private org.institute.alumni.config.Access access;

    @org.springframework.beans.factory.annotation.Autowired
    void setAccess(org.institute.alumni.config.Access access) {
        this.access = access;
    }

    @GetMapping
    public String shelf(Model model) {
        Map<String, Long> counts = new HashMap<>();
        for (Object[] row : entries.countsByTool()) {
            counts.put((String) row[0], ((Number) row[1]).longValue());
        }
        model.addAttribute("counts", counts);
        // An office sees the count of its own members' posts waiting, and only if it may read posts.
        model.addAttribute("waiting", !access.can("POSTS") ? 0L : entries.findByApprovedFalseOrderByCreatedAtAsc().stream()
                .filter(e -> access.isSuper() || (e.getAuthor() != null && access.covers(e.getAuthor()))).count());
        return "tools/shelf";
    }

    // ------------------------------------------------------------ pages of their own

    @GetMapping("/invite")
    public String invite(Model model) {
        String link = ServletUriComponentsBuilder.fromCurrentContextPath().path("/register").build().toUriString();
        model.addAttribute("link", link);
        model.addAttribute("subject", "Join us on the " + site.getShortName() + " alumni site");
        model.addAttribute("message", "The alumni office has put the directory, reunions and chapter meets in one place. "
                + "Register with your roll number and the office will check and approve you: " + link);
        return "tools/invite";
    }

    @GetMapping("/albums")
    public String albums() {
        return "tools/albums";
    }

    @GetMapping("/batches")
    public String batches(Model model) {
        List<Object[]> rows = new ArrayList<>(alumni.countByBatchYear());
        Collections.reverse(rows);
        model.addAttribute("rows", rows);
        return "tools/batches";
    }

    @GetMapping("/card")
    public String card(Model model) {
        Alumnus me = current.get().orElse(null);
        model.addAttribute("me", me);
        if (me != null) {
            model.addAttribute("memberNo", String.format("%s-%d-%05d", site.getShortName(), me.getBatch().getYear(), me.getId()));
        }
        return "tools/card";
    }

    @GetMapping("/payments")
    public String payments(Model model) {
        AccountPrincipal me = site.getMe();
        model.addAttribute("pledges", me == null ? List.of() : pledges.findByEmailIgnoreCaseOrderByCreatedAtDesc(me.getUsername()));
        return "tools/payments";
    }

    // ------------------------------------------------------------ boards

    @GetMapping("/{key}")
    public String board(@PathVariable("key") String key, Model model) {
        Tool tool = shelf.find(key).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!tool.isBoard()) {
            return "redirect:" + tool.getPath();
        }
        model.addAttribute("form", new EntryForm());
        fill(model, tool);
        return "tools/board";
    }

    /** "Sign in to take part": signing in is required here, so the visitor signs in and comes straight back. */
    @GetMapping("/{key}/join")
    public String join(@PathVariable("key") String key) {
        Tool tool = shelf.find(key).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        return "redirect:" + (tool.isBoard() ? "/tools/" + tool.key + "#add" : tool.getPath());
    }

    @PostMapping("/{key}")
    public String add(@PathVariable("key") String key, @Valid @ModelAttribute("form") EntryForm form, BindingResult errors,
            Model model, RedirectAttributes redirect) {
        Tool tool = boardOf(key);
        if (tool.office && !access.can("POSTS")) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        List<String> choices = lines(form.getOptions());
        if (tool.isPoll() && (choices.size() < 2 || choices.size() > 8)) {
            errors.rejectValue("options", "count", "Give between two and eight choices, one on each line");
        }
        if (tool.isPoll() && choices.stream().anyMatch(choice -> choice.length() > 140)) {
            errors.rejectValue("options", "long", "Keep each choice under 140 characters");
        }
        if (tool.isLedger() && form.getAmount() == null) {
            errors.rejectValue("amount", "need", "Enter the amount in whole rupees");
        }
        if (tool.dated && form.getOnDate() == null) {
            errors.rejectValue("onDate", "need", "Choose the date");
        }
        if (errors.hasErrors()) {
            fill(model, tool);
            model.addAttribute("openForm", true);
            return "tools/board";
        }

        ToolEntry entry = new ToolEntry();
        entry.setTool(tool.key);
        entry.setTitle(form.getTitle().trim());
        entry.setBody(clean(form.getBody()));
        entry.setTag(tool.tagLabel == null ? null : clean(form.getTag()));
        entry.setPlace(tool.placeLabel == null ? null : clean(form.getPlace()));
        entry.setLink(tool.linkLabel == null ? null : clean(form.getLink()));
        if (tool.isLedger()) {
            entry.setAmountRupees("in".equals(form.getDirection()) ? form.getAmount() : -form.getAmount());
        }
        entry.setOnDate(tool.dated ? form.getOnDate() : null);
        entry.setAuthor(current.get().orElse(null));
        entry.setAuthorName(site.getMe().getDisplayName());
        boolean waits = tool.moderated && !site.isAdmin();
        entry.setApproved(!waits);
        if (tool.isPoll()) {
            choices.forEach(choice -> entry.getOptions().add(new ToolOption(entry, choice, 0)));
        }
        entries.save(entry);
        news.forget();
        if (site.isAdmin()) {
            log.record("Added to " + tool.name, entry.getTitle());
        }
        redirect.addFlashAttribute("notice", waits
                ? "Thank you. The alumni office reads each " + tool.noun + " before it appears here."
                : "Added.");
        return "redirect:/tools/" + tool.key;
    }

    @PostMapping("/{key}/{id}/reply")
    public String reply(@PathVariable("key") String key, @PathVariable("id") Long id,
            @RequestParam(name = "text", required = false) String text, RedirectAttributes redirect) {
        Tool tool = boardOf(key);
        if (!tool.isThread()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        ToolEntry entry = entryOf(tool, id);
        String words = text == null ? "" : text.trim();
        if (words.isEmpty() || words.length() > 1000) {
            redirect.addFlashAttribute("notice", "A reply needs some words, and fewer than 1,000 characters.");
        } else {
            entry.getReplies().add(new ToolReply(entry, site.getMe().getDisplayName(), words));
            entries.save(entry);
            redirect.addFlashAttribute("notice", tool.privateReplies
                    ? "Thank you. Only the alumni office sees what you wrote; they will follow it up."
                    : "Posted.");
        }
        return "redirect:/tools/" + tool.key + "#e" + id;
    }

    /** One vote for each account. The vote row remembers who voted, never what for. */
    @PostMapping("/{key}/{id}/vote")
    @Transactional
    public String vote(@PathVariable("key") String key, @PathVariable("id") Long id,
            @RequestParam(name = "option", required = false) Long optionId, RedirectAttributes redirect) {
        Tool tool = boardOf(key);
        if (!tool.isPoll()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        ToolEntry entry = entryOf(tool, id);
        String voter = site.getMe().getUsername();
        if (optionId == null) {
            redirect.addFlashAttribute("notice", "Choose one first, then press Vote.");
        } else if (votes.existsByEntryAndVoterIgnoreCase(entry, voter)) {
            redirect.addFlashAttribute("notice", "You have already voted in this one.");
        } else {
            ToolOption choice = entry.getOptions().stream().filter(option -> option.getId().equals(optionId)).findFirst()
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
            choice.setVotes(choice.getVotes() + 1);
            votes.save(new ToolVote(entry, voter));
            entries.save(entry);
            redirect.addFlashAttribute("notice", "Your vote is counted.");
        }
        return "redirect:/tools/" + tool.key + "#e" + id;
    }

    // ------------------------------------------------------------ helpers

    private Tool boardOf(String key) {
        return shelf.find(key).filter(tool -> tool.isBoard())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private ToolEntry entryOf(Tool tool, Long id) {
        return entries.findById(id).filter(entry -> entry.isApproved() && tool.key.equals(entry.getTool()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private void fill(Model model, Tool tool) {
        boolean locked = tool.membersOnly && !site.isSignedIn();
        List<ToolEntry> list = locked ? List.of() : entries.findByToolAndApprovedTrueOrderByCreatedAtDescIdDesc(tool.key);
        model.addAttribute("tool", tool);
        model.addAttribute("locked", locked);
        model.addAttribute("entries", list);
        model.addAttribute("canPost", site.isSignedIn() && (!tool.office || access.can("POSTS")));
        model.addAttribute("showReplies", !tool.privateReplies || site.isAdmin());

        Set<Long> voted = new HashSet<>();
        AccountPrincipal me = site.getMe();
        if (me != null && tool.isPoll()) {
            votes.findByVoterIgnoreCase(me.getUsername()).forEach(vote -> voted.add(vote.getEntry().getId()));
        }
        model.addAttribute("voted", voted);

        if (tool.isLedger()) {
            long in = 0;
            long out = 0;
            for (ToolEntry line : list) {
                long amount = line.getAmountRupees() == null ? 0 : line.getAmountRupees();
                if (amount >= 0) { in += amount; } else { out -= amount; }
            }
            model.addAttribute("moneyIn", in);
            model.addAttribute("moneyOut", out);
            model.addAttribute("balance", in - out);
        }
    }

    private static String clean(String text) {
        return text == null || text.isBlank() ? null : text.trim();
    }

    private static List<String> lines(String text) {
        return text == null ? List.of() : text.lines().map(line -> line.trim()).filter(line -> !line.isEmpty()).toList();
    }
}
