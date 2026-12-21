package org.institute.alumni.web;

import jakarta.validation.Valid;
import org.institute.alumni.domain.Fund;
import org.institute.alumni.domain.Pledge;
import org.institute.alumni.repository.FundRepository;
import org.institute.alumni.service.CurrencyService;
import org.institute.alumni.service.GivingService;
import org.institute.alumni.service.PledgeForm;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class GivingController {

    private final FundRepository funds;
    private final GivingService giving;
    private final CurrencyService currency;
    private final CurrentAlumnus current;

    public GivingController(FundRepository funds, GivingService giving, CurrencyService currency, CurrentAlumnus current) {
        this.funds = funds;
        this.giving = giving;
        this.currency = currency;
        this.current = current;
    }

    /** The currency to show beside rupees, or null for rupees only. */
    private String pick(String code) {
        return currency.supports(code) ? code : null;
    }

    @GetMapping("/giving")
    public String list(@RequestParam(name = "currency", required = false) String code, Model model) {
        model.addAttribute("funds", funds.findAllByOrderByFeaturedDescNameAsc());
        model.addAttribute("cur", pick(code));
        model.addAttribute("curq", pick(code) == null ? "" : "?currency=" + pick(code));
        return "giving";
    }

    private Fund find(String slug) {
        return funds.findBySlug(slug).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    @GetMapping("/giving/{slug}")
    public String fund(@PathVariable("slug") String slug,
            @RequestParam(name = "currency", required = false) String code, Model model) {
        model.addAttribute("fund", find(slug));
        model.addAttribute("cur", pick(code));
        if (!model.containsAttribute("pledgeForm")) {
            PledgeForm form = new PledgeForm();
            current.get().ifPresent(a -> {
                form.setName(a.getFullName());
                form.setEmail(a.getEmail());
            });
            model.addAttribute("pledgeForm", form);
        }
        return "fund";
    }

    @PostMapping("/giving/{slug}/pledge")
    public String pledge(@PathVariable("slug") String slug, @Valid @ModelAttribute("pledgeForm") PledgeForm form,
            BindingResult errors, Model model, RedirectAttributes redirect) {
        Fund fund = find(slug);
        if (errors.hasErrors()) {
            model.addAttribute("fund", fund);
            model.addAttribute("cur", null);
            return "fund";
        }
        Pledge pledge = giving.pledge(fund, form, current.get().orElse(null));
        redirect.addFlashAttribute("notice", "Thank you. Your pledge is recorded under reference "
                + pledge.getGatewayReference() + ". This is a demonstration: no payment has been taken.");
        return "redirect:/giving/" + fund.getSlug() + "#pledge";
    }
}
