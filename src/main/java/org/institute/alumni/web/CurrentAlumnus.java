package org.institute.alumni.web;

import java.util.Optional;
import org.institute.alumni.config.AccountPrincipal;
import org.institute.alumni.config.Site;
import org.institute.alumni.domain.Alumnus;
import org.institute.alumni.repository.AlumnusRepository;
import org.springframework.stereotype.Component;

/** The alumnus record behind the signed-in account, if there is one. */
@Component
public class CurrentAlumnus {

    private final Site site;
    private final AlumnusRepository alumni;

    public CurrentAlumnus(Site site, AlumnusRepository alumni) {
        this.site = site;
        this.alumni = alumni;
    }

    public Optional<Alumnus> get() {
        AccountPrincipal me = site.getMe();
        return me == null || me.getAlumnusId() == null ? Optional.empty() : alumni.findById(me.getAlumnusId());
    }
}
