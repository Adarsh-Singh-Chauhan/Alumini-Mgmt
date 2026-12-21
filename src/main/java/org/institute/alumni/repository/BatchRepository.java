package org.institute.alumni.repository;

import java.util.*;
import org.institute.alumni.domain.*;
import org.springframework.data.jpa.repository.*;

public interface BatchRepository extends JpaRepository<Batch, Long> {

    Optional<Batch> findByYear(int year);
    List<Batch> findAllByOrderByYearDesc();
}
