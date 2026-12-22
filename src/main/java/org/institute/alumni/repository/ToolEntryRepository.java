package org.institute.alumni.repository;

import java.util.List;
import org.institute.alumni.domain.ToolEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ToolEntryRepository extends JpaRepository<ToolEntry, Long> {

    List<ToolEntry> findByToolAndApprovedTrueOrderByCreatedAtDescIdDesc(String tool);
    List<ToolEntry> findByApprovedFalseOrderByCreatedAtAsc();
    long countByApprovedFalse();
    boolean existsByToolAndTitle(String tool, String title);

    @Query("select e.tool, count(e) from ToolEntry e where e.approved = true group by e.tool")
    List<Object[]> countsByTool();
}
