package org.institute.alumni.repository;

import java.util.*;
import org.institute.alumni.domain.*;
import org.springframework.data.jpa.repository.*;

public interface FundRepository extends JpaRepository<Fund, Long> {

    Optional<Fund> findBySlug(String slug);
    Optional<Fund> findFirstByFeaturedTrue();
    List<Fund> findAllByOrderByFeaturedDescNameAsc();
}
