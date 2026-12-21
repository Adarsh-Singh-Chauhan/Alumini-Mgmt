package org.institute.alumni.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.institute.alumni.service.OfficeLog;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.http.HttpStatus;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * One list page and one add-or-edit form for a kind of record. Each kind
 * (reunions, chapters, funds...) is a small subclass in AdminCrudControllers.
 */
public abstract class AdminCrud<T> {

    /** A line in the list page. */
    public record Row(Long id, String label, String detail) {
        public Long getId() { return id; }
        public String getLabel() { return label; }
        public String getDetail() { return detail; }
    }

    protected abstract JpaRepository<T, Long> repo();
    protected abstract T blank();
    /** The path segment and form template suffix, such as "reunions". */
    protected abstract String slug();
    protected abstract String title();
    protected abstract Row row(T item);

    /** Last-minute tidying before a save, such as filling in a slug. */
    protected void beforeSave(T item) {}

    /** Work that needs the saved record, such as a chapter's next meet. */
    protected void afterSave(T item, HttpServletRequest request) {}

    /** Extra model values a form needs. */
    protected void decorate(Model model, T item) {}

    private OfficeLog officeLog;

    @Autowired
    public void setOfficeLog(OfficeLog officeLog) {
        this.officeLog = officeLog;
    }

    /**
     * Edits bind on top of the stored record, so fields the form does not show are kept.
     * The records edited here have no setter for their id, so a form can never change which record it saves.
     */
    @ModelAttribute("item")
    public T item(@RequestParam(name = "id", required = false) Long id) {
        return id == null ? blank()
                : repo().findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    @ModelAttribute
    public void common(Model model) {
        model.addAttribute("slug", slug());
        model.addAttribute("title", title());
    }

    @GetMapping
    public String list(Model model) {
        List<Row> rows = repo().findAll().stream().map(this::row).toList();
        model.addAttribute("rows", rows);
        return "admin/list";
    }

    @GetMapping("/edit")
    public String edit(@ModelAttribute("item") T item, Model model) {
        decorate(model, item);
        return "admin/form-" + slug();
    }

    @PostMapping("/save")
    public String save(@Valid @ModelAttribute("item") T item, BindingResult errors, Model model,
            HttpServletRequest request, RedirectAttributes redirect) {
        if (errors.hasErrors()) {
            decorate(model, item);
            return "admin/form-" + slug();
        }
        beforeSave(item);
        T saved = repo().save(item);
        if (officeLog != null) {
            officeLog.record("Saved a record", title());
        }
        afterSave(saved, request);
        redirect.addFlashAttribute("notice", "Saved.");
        return "redirect:/admin/" + slug();
    }
}
