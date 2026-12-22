package org.institute.alumni.repository;

import java.util.List;
import org.institute.alumni.domain.CustomField;
import org.institute.alumni.domain.Institution;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CustomFieldRepository extends JpaRepository<CustomField, Long> {

    List<CustomField> findByInstitutionOrderByOrderAscIdAsc(Institution institution);

    List<CustomField> findByInstitutionAndActiveTrueOrderByOrderAscIdAsc(Institution institution);

    List<CustomField> findByActiveTrueOrderByInstitutionIdAscOrderAscIdAsc();

    long countByInstitution(Institution institution);
}
