package org.institute.alumni.repository;

import java.util.*;
import org.institute.alumni.domain.*;
import org.springframework.data.jpa.repository.*;

public interface SiteFigureRepository extends JpaRepository<SiteFigure, Long> {

    List<SiteFigure> findAllByOrderBySortOrderAsc();
}
