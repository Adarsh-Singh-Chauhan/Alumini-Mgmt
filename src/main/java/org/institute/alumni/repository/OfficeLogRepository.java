package org.institute.alumni.repository;

import java.util.List;
import org.institute.alumni.domain.OfficeLogEntry;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OfficeLogRepository extends JpaRepository<OfficeLogEntry, Long> {

    List<OfficeLogEntry> findTop100ByOrderByIdDesc();
    List<OfficeLogEntry> findByAtGreaterThanEqual(java.time.LocalDateTime from);
}
