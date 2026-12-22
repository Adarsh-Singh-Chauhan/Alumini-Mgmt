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

    /** When each post of the last weeks was made, for the posts-each-week chart. */
    @org.springframework.data.jpa.repository.Query("select e.createdAt from ToolEntry e where e.createdAt >= :since")
    List<java.time.LocalDateTime> postedSince(@org.springframework.data.repository.query.Param("since") java.time.LocalDateTime since);
}
