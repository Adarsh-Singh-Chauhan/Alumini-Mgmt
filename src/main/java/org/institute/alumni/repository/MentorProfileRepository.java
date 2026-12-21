package org.institute.alumni.repository;

import java.util.*;
import org.institute.alumni.domain.*;
import org.springframework.data.jpa.repository.*;

public interface MentorProfileRepository extends JpaRepository<MentorProfile, Long> {

    List<MentorProfile> findAllByOrderByAreaAscIdAsc();
}
