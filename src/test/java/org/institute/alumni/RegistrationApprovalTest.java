package org.institute.alumni;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.institute.alumni.domain.Alumnus;
import org.institute.alumni.domain.UserAccount;
import org.institute.alumni.repository.AlumnusRepository;
import org.institute.alumni.repository.ProgrammeRepository;
import org.institute.alumni.repository.UserAccountRepository;
import org.institute.alumni.service.DirectoryQuery;
import org.institute.alumni.service.DirectoryService;
import org.institute.alumni.service.RegistrationForm;
import org.institute.alumni.service.RegistrationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class RegistrationApprovalTest {

    @Autowired RegistrationService registration;
    @Autowired DirectoryService directory;
    @Autowired AlumnusRepository alumni;
    @Autowired UserAccountRepository accounts;
    @Autowired ProgrammeRepository programmes;
    @Autowired PasswordEncoder encoder;
    @Autowired org.institute.alumni.repository.InstitutionRepository institutions;

    private RegistrationForm form(String name, String email) {
        RegistrationForm f = new RegistrationForm();
        f.setFullName(name);
        f.setInstitutionId(institutions.findFirstByShortNameIgnoreCase("YIT").orElseThrow().getId());
        f.setProgrammeId(programmes.findByCode("B.Tech").orElseThrow().getId());
        f.setBatchYear(2011);
        f.setRollNumber("BT/2011/077");
        f.setEmail(email);
        f.setCity("Kochi");
        f.setCountry("India");
        f.setPassword("a-password-for-tests");
        return f;
    }

    private long inDirectory(String name) {
        DirectoryQuery q = new DirectoryQuery();
        q.setName(name);
        return directory.search(q, true, 1).getTotalElements();
    }

    @Test
    void aNewRegistrationWaitsForTheOffice() {
        Alumnus a = registration.register(form("Nandini Tharakan", "Nandini.Tharakan@alumni.example"));
        UserAccount account = accounts.findByAlumnus(a).orElseThrow();

        assertThat(a.isApproved()).isFalse();
        assertThat(account.isEnabled()).isFalse();
        assertThat(account.getEmail()).isEqualTo("nandini.tharakan@alumni.example");
        assertThat(a.getInstitution().getShortName()).isEqualTo("YIT");
        assertThat(account.getPasswordHash()).isNotEqualTo("a-password-for-tests");
        assertThat(encoder.matches("a-password-for-tests", account.getPasswordHash())).isTrue();
        assertThat(inDirectory("Nandini Tharakan")).isZero();
        assertThat(registration.emailTaken("NANDINI.THARAKAN@alumni.example")).isTrue();
    }

    @Test
    void approvalOpensTheSignInAndListsTheMember() {
        Alumnus a = registration.register(form("Ravindra Kottayil", "ravindra.kottayil@alumni.example"));

        registration.approve(a.getId());

        assertThat(alumni.findById(a.getId()).orElseThrow().isApproved()).isTrue();
        assertThat(accounts.findByAlumnus(a).orElseThrow().isEnabled()).isTrue();
        assertThat(inDirectory("Ravindra Kottayil")).isEqualTo(1);
    }

    @Test
    void turningARegistrationAwayRemovesIt() {
        Alumnus a = registration.register(form("Shalini Edathil", "shalini.edathil@alumni.example"));

        registration.reject(a.getId());

        assertThat(alumni.findById(a.getId())).isEmpty();
        assertThat(accounts.findByEmailIgnoreCase("shalini.edathil@alumni.example")).isEmpty();
    }

    @Test
    void anApprovedMemberCannotBeTurnedAway() {
        Alumnus meera = alumni.findFirstByFullName("Meera Krishnan").orElseThrow();

        assertThatThrownBy(() -> registration.reject(meera.getId())).isInstanceOf(IllegalStateException.class);
    }
}
