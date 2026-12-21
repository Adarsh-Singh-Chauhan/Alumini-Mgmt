package org.institute.alumni.repository;

import java.util.*;
import org.institute.alumni.domain.*;
import org.springframework.data.jpa.repository.*;

public interface PledgeRepository extends JpaRepository<Pledge, Long> {

    List<Pledge> findByFundOrderByCreatedAtDesc(Fund fund);

    @Query("select coalesce(sum(p.amountRupees), 0) from Pledge p")
    long totalPledged();
    List<Pledge> findByEmailIgnoreCaseOrderByCreatedAtDesc(String email);
}
