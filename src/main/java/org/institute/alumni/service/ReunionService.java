package org.institute.alumni.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.institute.alumni.domain.Alumnus;
import org.institute.alumni.domain.Reunion;
import org.institute.alumni.domain.Rsvp;
import org.institute.alumni.repository.ReunionRepository;
import org.institute.alumni.repository.RsvpRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReunionService {

    private final ReunionRepository reunions;
    private final RsvpRepository rsvps;

    public ReunionService(ReunionRepository reunions, RsvpRepository rsvps) {
        this.reunions = reunions;
        this.rsvps = rsvps;
    }

    public List<Reunion> upcoming() {
        return reunions.findByStartDateGreaterThanEqualOrderByStartDateAsc(LocalDate.now());
    }

    public List<Reunion> past() {
        return reunions.findByStartDateLessThanOrderByStartDateDesc(LocalDate.now());
    }

    /** Three tiles for the home page: the next three, or the latest three once the season is over. */
    public List<Reunion> forHome() {
        List<Reunion> next = upcoming();
        if (next.size() >= 3) {
            return next.subList(0, 3);
        }
        return reunions.findTop3ByOrderByStartDateDesc().reversed();
    }

    public boolean isOpen(Reunion reunion) {
        LocalDate last = reunion.getEndDate() != null ? reunion.getEndDate() : reunion.getStartDate();
        return !last.isBefore(LocalDate.now());
    }

    /** One reply per email address for each reunion; replying again updates the first reply. */
    @Transactional
    public Rsvp rsvp(Reunion reunion, RsvpForm form, Alumnus alumnus) {
        if (!isOpen(reunion)) {
            throw new IllegalStateException("This reunion is over");
        }
        String email = form.getEmail().trim().toLowerCase();
        Rsvp rsvp = rsvps.findFirstByReunionAndEmailIgnoreCase(reunion, email).orElseGet(Rsvp::new);
        rsvp.setReunion(reunion);
        rsvp.setName(form.getName().trim());
        rsvp.setEmail(email);
        rsvp.setAlumnus(alumnus);
        rsvp.setAttending(form.isAttending());
        rsvp.setGuests(form.isAttending() ? form.getGuests() : 0);
        rsvp.setNeedsHostelRoom(form.isAttending() && form.isNeedsHostelRoom());
        rsvp.setCreatedAt(LocalDateTime.now());
        return rsvps.save(rsvp);
    }
}
