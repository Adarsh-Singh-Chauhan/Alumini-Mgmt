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

    /** True for records that belong to the whole platform (such as the home page figures): only the super admin edits them. */
    protected boolean platformWide() { return false; }

    private OfficeLog officeLog;
    private org.institute.alumni.config.Access access;

    @Autowired
    public void setAccess(org.institute.alumni.config.Access access) {
        this.access = access;
    }

    /**
     * A form sets only a record's own plain fields (text, numbers, dates, yes or no). Its id, its institution
     * and the people or issues it links to are never taken from a request, so one office cannot move a record
     * or reach into another's. The list is worked out from the record's class, so a new field is covered too.
     */
    @org.springframework.web.bind.annotation.InitBinder("item")
    public void guard(org.springframework.web.bind.WebDataBinder binder) {
        Object target = binder.getTarget();
        if (target == null) {
            return;
        }
        java.util.List<String> plain = new java.util.ArrayList<>();
        for (java.beans.PropertyDescriptor d : org.springframework.beans.BeanUtils.getPropertyDescriptors(target.getClass())) {
            if (d.getWriteMethod() != null && !"id".equals(d.getName())
                    && org.springframework.beans.BeanUtils.isSimpleValueType(d.getPropertyType())) {
                plain.add(d.getName());
            }
        }
        binder.setAllowedFields(plain.toArray(String[]::new));
    }

    /** May the signed-in admin edit this record? The super admin: always. Others: only their own institution's. */
    private boolean mine(T item) {
        if (access.isSuper()) {
            return true;
        }
        if (platformWide() || !(item instanceof org.institute.alumni.domain.Owned owned) || owned.getInstitution() == null) {
            return false;
        }
        return access.scope().map(i -> i.getId().equals(owned.getInstitution().getId())).orElse(false);
    }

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
        if (platformWide() && !access.isSuper()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        if (id == null) {
            return blank();
        }
        T found = repo().findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!mine(found)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        return found;
    }

    @ModelAttribute
    public void common(Model model) {
        model.addAttribute("slug", slug());
        model.addAttribute("title", title());
    }

    @GetMapping
    public String list(Model model) {
        List<Row> rows = repo().findAll().stream().filter(this::mine).map(this::row).toList();
        model.addAttribute("rows", rows);
        model.addAttribute("scopeName", access.institutionName());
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
        if (item instanceof org.institute.alumni.domain.Owned owned && owned.getInstitution() == null) {
            // A new record belongs to the office that made it. The super admin's stay platform-wide.
            access.scope().ifPresent(owned::setInstitution);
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
