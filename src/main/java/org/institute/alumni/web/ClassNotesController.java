package org.institute.alumni.web;

import jakarta.validation.Valid;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.institute.alumni.domain.Alumnus;
import org.institute.alumni.domain.ClassNote;
import org.institute.alumni.repository.ClassNoteRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class ClassNotesController {

    private final ClassNoteRepository notes;
    private final CurrentAlumnus current;

    public ClassNotesController(ClassNoteRepository notes, CurrentAlumnus current) {
        this.notes = notes;
        this.current = current;
    }

    private void fill(Model model) {
        Map<Integer, List<ClassNote>> byYear = new LinkedHashMap<>();
        for (ClassNote note : notes.findByApprovedTrueOrderByBatch_YearDescCreatedAtDesc()) {
            byYear.computeIfAbsent(note.getBatch().getYear(), y -> new ArrayList<>()).add(note);
        }
        model.addAttribute("byYear", byYear);
        model.addAttribute("author", current.get().orElse(null));
    }

    @GetMapping("/class-notes")
    public String list(Model model) {
        fill(model);
        if (!model.containsAttribute("noteForm")) {
            model.addAttribute("noteForm", new NoteForm());
        }
        return "class-notes";
    }

    /** A new note waits for the alumni office before it appears. */
    @PostMapping("/class-notes")
    public String write(@Valid @ModelAttribute("noteForm") NoteForm form, BindingResult errors, Model model,
            RedirectAttributes redirect) {
        Alumnus author = current.get().orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN));
        if (errors.hasErrors()) {
            fill(model);
            return "class-notes";
        }
        ClassNote note = new ClassNote();
        note.setBatch(author.getBatch());
        note.setAuthor(author);
        note.setText(form.getText().trim());
        note.setApproved(false);
        notes.save(note);
        redirect.addFlashAttribute("notice", "Thank you. Your note is with the alumni office and will appear once it has been read.");
        return "redirect:/class-notes#write";
    }
}
