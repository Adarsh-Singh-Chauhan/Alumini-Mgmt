package org.institute.alumni.repository;

import java.util.List;
import org.institute.alumni.domain.ToolEntry;
import org.institute.alumni.domain.ToolVote;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ToolVoteRepository extends JpaRepository<ToolVote, Long> {

    boolean existsByEntryAndVoterIgnoreCase(ToolEntry entry, String voter);
    List<ToolVote> findByVoterIgnoreCase(String voter);
}
