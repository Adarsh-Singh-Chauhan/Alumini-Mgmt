package org.institute.alumni;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;
import org.institute.alumni.domain.Institution;
import org.institute.alumni.domain.Privilege;
import org.institute.alumni.domain.Role;
import org.institute.alumni.domain.UserAccount;
import org.institute.alumni.repository.AlumnusRepository;
import org.institute.alumni.repository.InstitutionRepository;
import org.institute.alumni.repository.ProgrammeRepository;
import org.institute.alumni.repository.UserAccountRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

/** The super admin's Logins page: making a login of each kind, handing over its password, replacing and suspending. */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class LoginsTest {

    static final String SUPER = "super@teambytes.example";
    static final String YIT_ADMIN = "admin@alumni.example";
    static final String ALUMNA = "ananya.rao@alumni.example";

    @Autowired WebApplicationContext context;
    @Autowired UserDetailsService users;
    @Autowired UserAccountRepository accounts;
    @Autowired AlumnusRepository alumni;
    @Autowired InstitutionRepository institutions;
    @Autowired ProgrammeRepository programmes;
    @Autowired PasswordEncoder encoder;
    MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    private RequestPostProcessor as(String email) {
        return user(users.loadUserByUsername(email));
    }

    private Institution institution(String shortName) {
        return institutions.findFirstByShortNameIgnoreCase(shortName).orElseThrow();
    }

    private UserAccount account(String email) {
        return accounts.findByEmailIgnoreCase(email).orElseThrow();
    }

    /** The password shown once after a login is made or reset. */
    @SuppressWarnings("unchecked")
    private static String shownPassword(MvcResult result) {
        Map<String, String> credentials = (Map<String, String>) result.getFlashMap().get("credentials");
        assertThat(credentials).as("a password is shown once").isNotNull();
        return credentials.get("password");
    }

    @Test
    void onlyTheSuperAdminSeesAndMakesLogins() throws Exception {
        mvc.perform(get("/super/logins")).andExpect(status().is3xxRedirection());
        mvc.perform(get("/super/logins").with(as(ALUMNA))).andExpect(status().isForbidden());
        mvc.perform(get("/super/logins").with(as(YIT_ADMIN))).andExpect(status().isForbidden());
        mvc.perform(post("/super/logins").with(csrf()).with(as(YIT_ADMIN)).param("kind", "SUPER").param("email", "sneak@alumni.example"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/super/logins/" + account(ALUMNA).getId() + "/reset").with(csrf()).with(as(YIT_ADMIN)))
                .andExpect(status().isForbidden());
        assertThat(accounts.existsByEmailIgnoreCase("sneak@alumni.example")).isFalse();

        // The default list is the platform team and the offices; members are found by asking for them.
        mvc.perform(get("/super/logins").with(as(SUPER))).andExpect(status().isOk())
                .andExpect(content().string(containsString(SUPER)))
                .andExpect(content().string(containsString(">" + YIT_ADMIN + "<")))
                .andExpect(content().string(not(containsString(ALUMNA))))
                .andExpect(content().string(containsString("This is you")));
        mvc.perform(get("/super/logins").param("show", "alumni").param("q", "ananya").with(as(SUPER))).andExpect(status().isOk())
                .andExpect(content().string(containsString(ALUMNA)))
                .andExpect(content().string(not(containsString(">" + YIT_ADMIN + "<"))));
        mvc.perform(get("/super/logins").param("show", "admins").param("institution", String.valueOf(institution("SPS").getId())).with(as(SUPER)))
                .andExpect(content().string(containsString("school.admin@alumni.example")))
                .andExpect(content().string(not(containsString(">" + YIT_ADMIN + "<"))));
    }

    @Test
    void aLoginOfEachKindIsMadeAndItsPasswordWorks() throws Exception {
        Institution dce = institution("DCE");

        // The platform team: everything.
        String teamPass = shownPassword(mvc.perform(post("/super/logins").with(csrf()).with(as(SUPER))
                .param("kind", "SUPER").param("name", "Meera, platform team").param("email", "Meera@TeamBytes.example"))
                .andExpect(status().is3xxRedirection()).andReturn());
        UserAccount team = account("meera@teambytes.example");
        assertThat(team.getRole()).isEqualTo(Role.SUPER_ADMIN);
        assertThat(team.isEnabled()).isTrue();
        assertThat(encoder.matches(teamPass, team.getPasswordHash())).isTrue();
        mvc.perform(get("/super").with(as("meera@teambytes.example"))).andExpect(status().isOk());

        // A desk of one institution gets the privileges of its kind, no more.
        String deskPass = shownPassword(mvc.perform(post("/super/logins").with(csrf()).with(as(SUPER))
                .param("kind", "STAFF").param("email", "desk@deccan.example").param("institution", String.valueOf(dce.getId())))
                .andExpect(status().is3xxRedirection()).andReturn());
        UserAccount desk = account("desk@deccan.example");
        assertThat(desk.getRole()).isEqualTo(Role.ADMIN);
        assertThat(desk.getInstitution().getId()).isEqualTo(dce.getId());
        assertThat(desk.getPrivileges()).containsExactlyInAnyOrder(Privilege.MEMBERS, Privilege.POSTS);
        assertThat(encoder.matches(deskPass, desk.getPasswordHash())).isTrue();
        mvc.perform(get("/admin").with(as("desk@deccan.example"))).andExpect(status().isOk());
        mvc.perform(get("/admin/funds").with(as("desk@deccan.example"))).andExpect(status().isForbidden());
        mvc.perform(get("/super").with(as("desk@deccan.example"))).andExpect(status().isForbidden());

        // A member: approved and able to sign in at once, with a password the super admin chose.
        mvc.perform(post("/super/logins").with(csrf()).with(as(SUPER))
                .param("kind", "ALUMNUS").param("name", "Kabir Sethi").param("email", "kabir.sethi@alumni.example")
                .param("institution", String.valueOf(dce.getId()))
                .param("programme", String.valueOf(programmes.findAllByOrderByCodeAsc().get(0).getId()))
                .param("batchYear", "2019").param("city", "Hyderabad").param("password", "kabir-first-login-01"))
                .andExpect(status().is3xxRedirection());
        UserAccount kabir = account("kabir.sethi@alumni.example");
        assertThat(kabir.getRole()).isEqualTo(Role.ALUMNUS);
        assertThat(kabir.isEnabled()).isTrue();
        assertThat(kabir.getAlumnus().isApproved()).isTrue();
        assertThat(kabir.getAlumnus().getInstitution().getId()).isEqualTo(dce.getId());
        assertThat(encoder.matches("kabir-first-login-01", kabir.getPasswordHash())).isTrue();
        mvc.perform(get("/account").with(as("kabir.sethi@alumni.example"))).andExpect(status().isOk());
        mvc.perform(get("/admin").with(as("kabir.sethi@alumni.example"))).andExpect(status().isForbidden());
    }

    @Test
    void aLoginThatCannotBeMadeIsRefusedWithNothingChanged() throws Exception {
        long before = accounts.count();
        Long yit = institution("YIT").getId();
        // An email already in use, a password too short, a desk with no institution, a member with no programme.
        mvc.perform(post("/super/logins").with(csrf()).with(as(SUPER)).param("kind", "SUPER").param("email", ALUMNA))
                .andExpect(status().is3xxRedirection());
        mvc.perform(post("/super/logins").with(csrf()).with(as(SUPER)).param("kind", "SUPER").param("email", "short@teambytes.example").param("password", "short"))
                .andExpect(status().is3xxRedirection());
        mvc.perform(post("/super/logins").with(csrf()).with(as(SUPER)).param("kind", "HEAD").param("email", "nowhere@alumni.example"))
                .andExpect(status().is3xxRedirection());
        mvc.perform(post("/super/logins").with(csrf()).with(as(SUPER)).param("kind", "ALUMNUS").param("name", "No Programme")
                .param("email", "noprog@alumni.example").param("institution", String.valueOf(yit)).param("batchYear", "2010").param("city", "Pune"))
                .andExpect(status().is3xxRedirection());
        mvc.perform(post("/super/logins").with(csrf()).with(as(SUPER)).param("kind", "HEAD").param("email", "not-an-email")
                .param("institution", String.valueOf(yit))).andExpect(status().is3xxRedirection());
        assertThat(accounts.count()).isEqualTo(before);

        // What was typed comes back, but never the password.
        MvcResult refused = mvc.perform(post("/super/logins").with(csrf()).with(as(SUPER)).param("kind", "SUPER")
                .param("email", "short@teambytes.example").param("name", "Shorty").param("password", "short")).andReturn();
        assertThat(refused.getFlashMap().get("draft").toString()).contains("Shorty").doesNotContain("short,").doesNotContain("password");
        assertThat(refused.getFlashMap().get("credentials")).isNull();
    }

    @Test
    void aPasswordIsReplacedAndALoginSuspended() throws Exception {
        UserAccount alumna = account(ALUMNA);
        String old = alumna.getPasswordHash();
        String fresh = shownPassword(mvc.perform(post("/super/logins/" + alumna.getId() + "/reset").with(csrf()).with(as(SUPER)))
                .andExpect(status().is3xxRedirection()).andReturn());
        assertThat(account(ALUMNA).getPasswordHash()).isNotEqualTo(old);
        assertThat(encoder.matches(fresh, account(ALUMNA).getPasswordHash())).isTrue();
        assertThat(encoder.matches("plaza-alumna-2012", account(ALUMNA).getPasswordHash())).isFalse();

        // Suspended: the login is switched off; switched on: it works again.
        mvc.perform(post("/super/logins/" + alumna.getId() + "/toggle").with(csrf()).with(as(SUPER))).andExpect(status().is3xxRedirection());
        assertThat(account(ALUMNA).isEnabled()).isFalse();
        assertThat(users.loadUserByUsername(ALUMNA).isEnabled()).isFalse();
        mvc.perform(post("/super/logins/" + alumna.getId() + "/toggle").with(csrf()).with(as(SUPER))).andExpect(status().is3xxRedirection());
        assertThat(account(ALUMNA).isEnabled()).isTrue();

        // An institution's desk is suspended the same way, and loses the admin desk at once.
        UserAccount desk = account(YIT_ADMIN);
        mvc.perform(post("/super/logins/" + desk.getId() + "/toggle").with(csrf()).with(as(SUPER))).andExpect(status().is3xxRedirection());
        assertThat(account(YIT_ADMIN).isEnabled()).isFalse();
    }

    @Test
    void thePlatformCannotLockItselfOut() throws Exception {
        UserAccount me = account(SUPER);
        // Not the login you are signed in with, and never the last platform login that is on.
        mvc.perform(post("/super/logins/" + me.getId() + "/toggle").with(csrf()).with(as(SUPER))).andExpect(status().is3xxRedirection());
        assertThat(account(SUPER).isEnabled()).isTrue();

        mvc.perform(post("/super/logins").with(csrf()).with(as(SUPER)).param("kind", "SUPER").param("email", "second@teambytes.example"))
                .andExpect(status().is3xxRedirection());
        UserAccount second = account("second@teambytes.example");
        // With two on, one may suspend the other; then the one left cannot be suspended by anyone.
        mvc.perform(post("/super/logins/" + me.getId() + "/toggle").with(csrf()).with(as("second@teambytes.example")))
                .andExpect(status().is3xxRedirection());
        assertThat(account(SUPER).isEnabled()).isFalse();
        mvc.perform(post("/super/logins/" + second.getId() + "/toggle").with(csrf()).with(as("second@teambytes.example")))
                .andExpect(status().is3xxRedirection());
        assertThat(account("second@teambytes.example").isEnabled()).isTrue();
        // The suspended one is out of the console straight away.
        mvc.perform(get("/super").with(as(SUPER))).andExpect(status().isForbidden());

        // A registration still waiting is not switched on from here: the office approves it.
        UserAccount waiting = accounts.findAll().stream()
                .filter(a -> a.getAlumnus() != null && !a.getAlumnus().isApproved()).findFirst().orElseThrow();
        mvc.perform(post("/super/logins/" + waiting.getId() + "/toggle").with(csrf()).with(as("second@teambytes.example")))
                .andExpect(status().is3xxRedirection());
        assertThat(accounts.findById(waiting.getId()).orElseThrow().isEnabled()).isFalse();
    }
}
