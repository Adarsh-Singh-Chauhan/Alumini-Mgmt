package org.institute.alumni.repository;

import java.util.*;
import org.institute.alumni.domain.*;
import org.springframework.data.jpa.repository.*;

public interface ChapterRepository extends JpaRepository<Chapter, Long> {

    Optional<Chapter> findBySlug(String slug);
    List<Chapter> findByAbroadOrderByMembersDesc(boolean abroad);
}
