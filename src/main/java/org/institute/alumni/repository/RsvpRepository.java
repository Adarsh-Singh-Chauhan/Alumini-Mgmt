package org.institute.alumni.repository;

import java.util.*;
import org.institute.alumni.domain.*;
import org.springframework.data.jpa.repository.*;

public interface RsvpRepository extends JpaRepository<Rsvp, Long> {

    List<Rsvp> findByReunionOrderByCreatedAtDesc(Reunion reunion);
    long countByReunionAndAttendingTrue(Reunion reunion);
    Optional<Rsvp> findFirstByReunionAndEmailIgnoreCase(Reunion reunion, String email);
}
