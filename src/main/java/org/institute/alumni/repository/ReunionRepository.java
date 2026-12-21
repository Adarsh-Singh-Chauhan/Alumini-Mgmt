package org.institute.alumni.repository;

import java.time.*;
import java.util.*;
import org.institute.alumni.domain.*;
import org.springframework.data.jpa.repository.*;

public interface ReunionRepository extends JpaRepository<Reunion, Long> {

    Optional<Reunion> findBySlug(String slug);
    List<Reunion> findByStartDateGreaterThanEqualOrderByStartDateAsc(LocalDate from);
    List<Reunion> findByStartDateLessThanOrderByStartDateDesc(LocalDate before);
    List<Reunion> findTop3ByOrderByStartDateDesc();
}
