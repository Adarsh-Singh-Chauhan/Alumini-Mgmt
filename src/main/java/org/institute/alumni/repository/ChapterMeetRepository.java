package org.institute.alumni.repository;

import java.time.*;
import java.util.*;
import org.institute.alumni.domain.*;
import org.springframework.data.jpa.repository.*;

public interface ChapterMeetRepository extends JpaRepository<ChapterMeet, Long> {

    Optional<ChapterMeet> findFirstByChapterAndStartsAtGreaterThanEqualOrderByStartsAtAsc(Chapter chapter, LocalDateTime from);
    Optional<ChapterMeet> findFirstByChapterOrderByStartsAtDesc(Chapter chapter);
}
