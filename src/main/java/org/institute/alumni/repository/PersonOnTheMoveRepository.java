package org.institute.alumni.repository;

import java.util.*;
import org.institute.alumni.domain.*;
import org.springframework.data.jpa.repository.*;

public interface PersonOnTheMoveRepository extends JpaRepository<PersonOnTheMove, Long> {

    List<PersonOnTheMove> findTop3ByPublishedTrueOrderByPostedOnDescIdAsc();
    List<PersonOnTheMove> findByPublishedTrueOrderByPostedOnDescIdAsc();
}
