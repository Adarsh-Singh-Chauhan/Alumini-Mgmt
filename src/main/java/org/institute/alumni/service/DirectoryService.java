package org.institute.alumni.service;

import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import org.institute.alumni.domain.Alumnus;
import org.institute.alumni.repository.AlumnusRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DirectoryService {

    public static final int PAGE_SIZE = 25;

    private final AlumnusRepository alumni;

    public DirectoryService(AlumnusRepository alumni) {
        this.alumni = alumni;
    }

    /**
     * Approved alumni matching the filters, a page at a time. Company is only
     * searchable by signed-in alumni, because signed-out visitors never see it.
     */
    @Transactional(readOnly = true)
    public Page<Alumnus> search(DirectoryQuery q, boolean signedIn, int page) {
        Specification<Alumnus> spec = (root, query, cb) -> {
            List<Predicate> where = new ArrayList<>();
            where.add(cb.isTrue(root.get("approved")));
            if (q.getName() != null) {
                where.add(cb.like(cb.lower(root.get("fullName")), contains(q.getName())));
            }
            if (q.getProgramme() != null) {
                where.add(cb.equal(root.get("programme").get("code"), q.getProgramme()));
            }
            if (q.getYear() != null) {
                where.add(cb.equal(root.get("batch").get("year"), q.getYear()));
            }
            if (q.getCity() != null) {
                where.add(cb.like(cb.lower(root.get("city")), contains(q.getCity())));
            }
            if (q.getCountry() != null) {
                where.add(cb.equal(root.get("country"), q.getCountry()));
            }
            if (signedIn && q.getCompany() != null) {
                where.add(cb.like(cb.lower(root.get("company")), contains(q.getCompany())));
            }
            return cb.and(where.toArray(Predicate[]::new));
        };
        return alumni.findAll(spec, PageRequest.of(Math.max(0, page - 1), PAGE_SIZE, Sort.by("fullName")));
    }

    private static String contains(String term) {
        return "%" + term.toLowerCase().replace("%", "").replace("_", "") + "%";
    }
}
