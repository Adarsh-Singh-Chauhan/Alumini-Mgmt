package org.institute.alumni;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.institute.alumni.domain.Reunion;
import org.institute.alumni.domain.Rsvp;
import org.institute.alumni.repository.ReunionRepository;
import org.institute.alumni.repository.RsvpRepository;
import org.institute.alumni.service.ReunionService;
import org.institute.alumni.service.RsvpForm;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class RsvpTest {

    @Autowired ReunionService service;
    @Autowired ReunionRepository reunions;
    @Autowired RsvpRepository rsvps;

    private RsvpForm form(boolean attending, int guests, boolean room) {
        RsvpForm f = new RsvpForm();
        f.setName("Kabir Oommen");
        f.setEmail("Kabir.Oommen@alumni.example");
        f.setAttending(attending);
        f.setGuests(guests);
        f.setNeedsHostelRoom(room);
        return f;
    }

    private Reunion next() {
        return service.upcoming().get(0);
    }

    @Test
    void recordsAReplyWithGuestsAndARoom() {
        Reunion reunion = next();
        long before = rsvps.countByReunionAndAttendingTrue(reunion);

        Rsvp saved = service.rsvp(reunion, form(true, 2, true), null);

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getEmail()).isEqualTo("kabir.oommen@alumni.example");
        assertThat(saved.getGuests()).isEqualTo(2);
        assertThat(saved.isNeedsHostelRoom()).isTrue();
        assertThat(rsvps.countByReunionAndAttendingTrue(reunion)).isEqualTo(before + 1);
    }

    @Test
    void replyingAgainChangesTheFirstReplyInsteadOfAddingOne() {
        Reunion reunion = next();
        Rsvp first = service.rsvp(reunion, form(true, 3, true), null);

        Rsvp second = service.rsvp(reunion, form(false, 3, true), null);

        assertThat(second.getId()).isEqualTo(first.getId());
        assertThat(second.isAttending()).isFalse();
        assertThat(second.getGuests()).isZero();
        assertThat(second.isNeedsHostelRoom()).isFalse();
        assertThat(rsvps.findByReunionOrderByCreatedAtDesc(reunion)).hasSize(1);
    }

    @Test
    void aReunionThatHasBeenHeldTakesNoReplies() {
        Reunion past = service.past().get(0);

        assertThat(service.isOpen(past)).isFalse();
        assertThatThrownBy(() -> service.rsvp(past, form(true, 0, false), null)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void theHomePageAlwaysHasThreeReunions() {
        assertThat(service.forHome()).hasSize(3);
        assertThat(reunions.count()).isGreaterThanOrEqualTo(6);
    }
}
