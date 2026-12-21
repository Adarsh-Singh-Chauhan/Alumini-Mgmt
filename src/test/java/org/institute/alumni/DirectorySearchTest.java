package org.institute.alumni;

import static org.assertj.core.api.Assertions.assertThat;

import org.institute.alumni.domain.Alumnus;
import org.institute.alumni.repository.AlumnusRepository;
import org.institute.alumni.service.DirectoryQuery;
import org.institute.alumni.service.DirectoryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class DirectorySearchTest {

    @Autowired DirectoryService directory;
    @Autowired AlumnusRepository alumni;

    @Test
    void findsAClassmateByPartOfTheName() {
        DirectoryQuery q = new DirectoryQuery();
        q.setName("krishnan");

        Page<Alumnus> found = directory.search(q, false, 1);

        assertThat(found.getContent()).extracting(a -> a.getFullName()).contains("Meera Krishnan");
        assertThat(found.getContent()).allMatch(a -> a.getFullName().toLowerCase().contains("krishnan"));
    }

    @Test
    void combinesProgrammeAndCountry() {
        DirectoryQuery q = new DirectoryQuery();
        q.setProgramme("B.Tech");
        q.setCountry("Singapore");

        Page<Alumnus> found = directory.search(q, false, 1);

        assertThat(found.getContent()).extracting(a -> a.getFullName()).contains("Arjun Bedi");
        assertThat(found.getContent()).allMatch(a -> a.getProgramme().getCode().equals("B.Tech") && a.getCountry().equals("Singapore"));
    }

    @Test
    void filtersByBatchYearAndCity() {
        DirectoryQuery q = new DirectoryQuery();
        q.setYear(2012);
        q.setCity("bengaluru");

        Page<Alumnus> found = directory.search(q, false, 1);

        assertThat(found.getContent()).extracting(a -> a.getFullName()).contains("Ananya Rao");
        assertThat(found.getContent()).allMatch(a -> a.getBatch().getYear() == 2012 && a.getCity().equals("Bengaluru"));
    }

    @Test
    void companyFilterOnlyWorksForSignedInAlumni() {
        DirectoryQuery q = new DirectoryQuery();
        q.setCompany("sahyadri");

        Page<Alumnus> signedOut = directory.search(q, false, 1);
        Page<Alumnus> signedIn = directory.search(q, true, 1);

        assertThat(signedOut.getTotalElements()).isEqualTo(alumni.countByApprovedTrue());
        assertThat(signedIn.getTotalElements()).isPositive().isLessThan(signedOut.getTotalElements());
        assertThat(signedIn.getContent()).allMatch(a -> a.getCompany().contains("Sahyadri"));
    }

    @Test
    void returnsTwentyFiveAPageInNameOrder() {
        Page<Alumnus> first = directory.search(new DirectoryQuery(), false, 1);
        Page<Alumnus> second = directory.search(new DirectoryQuery(), false, 2);

        assertThat(first.getContent()).hasSize(DirectoryService.PAGE_SIZE);
        assertThat(first.getTotalElements()).isGreaterThanOrEqualTo(300);
        assertThat(first.getContent()).extracting(a -> a.getFullName()).isSorted();
        assertThat(second.getContent()).doesNotContainAnyElementsOf(first.getContent());
    }

    @Test
    void leavesOutRegistrationsThatAreStillWaiting() {
        DirectoryQuery q = new DirectoryQuery();
        q.setName("Tanvi Kelkar");

        assertThat(directory.search(q, true, 1).getTotalElements()).isZero();
    }
}
