package org.institute.alumni.repository;

import java.util.*;
import org.institute.alumni.domain.*;
import org.springframework.data.jpa.repository.*;

public interface JobRepository extends JpaRepository<Job, Long> {

    List<Job> findAllByOrderByPostedOnDescIdDesc();
}
