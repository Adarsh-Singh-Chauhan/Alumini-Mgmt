package org.institute.alumni.repository;

import java.util.*;
import org.institute.alumni.domain.*;
import org.springframework.data.jpa.repository.*;

public interface MagazineIssueRepository extends JpaRepository<MagazineIssue, Long> {

    List<MagazineIssue> findAllByOrderByPublishedOnDesc();
}
