package org.institute.alumni.repository;

import java.util.List;
import org.institute.alumni.domain.CustomTool;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CustomToolRepository extends JpaRepository<CustomTool, Long> {

    List<CustomTool> findAllByOrderByIdAsc();

    boolean existsByKey(String key);
}
