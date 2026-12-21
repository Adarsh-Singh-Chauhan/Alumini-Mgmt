package org.institute.alumni.repository;

import java.util.*;
import org.institute.alumni.domain.*;
import org.springframework.data.jpa.repository.*;

public interface ClassNoteRepository extends JpaRepository<ClassNote, Long> {

    List<ClassNote> findByApprovedTrueOrderByBatch_YearDescCreatedAtDesc();
    List<ClassNote> findByApprovedFalseOrderByCreatedAtAsc();
    List<ClassNote> findByFeaturedTrueAndApprovedTrueOrderByBatch_YearAsc();
    List<ClassNote> findByAuthorAndApprovedTrueOrderByCreatedAtDesc(Alumnus author);
    long countByApprovedFalse();
}
