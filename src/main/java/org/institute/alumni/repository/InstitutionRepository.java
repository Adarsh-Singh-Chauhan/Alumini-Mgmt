package org.institute.alumni.repository;

import java.util.List;
import java.util.Optional;
import org.institute.alumni.domain.Institution;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InstitutionRepository extends JpaRepository<Institution, Long> {
    List<Institution> findAllByOrderByNameAsc();
    List<Institution> findByActiveTrueOrderByNameAsc();
    Optional<Institution> findFirstByShortNameIgnoreCase(String shortName);
}
