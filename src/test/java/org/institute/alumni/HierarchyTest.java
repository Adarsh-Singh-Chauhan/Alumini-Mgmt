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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.EnumSet;
import org.institute.alumni.domain.Alumnus;
import org.institute.alumni.domain.Institution;
import org.institute.alumni.domain.Privilege;
import org.institute.alumni.domain.Reunion;
import org.institute.alumni.domain.Role;
import org.institute.alumni.domain.UserAccount;
import org.institute.alumni.repository.AlumnusRepository;
import org.institute.alumni.repository.InstitutionRepository;
import org.institute.alumni.repository.ReunionRepository;
import org.institute.alumni.repository.UserAccountRepository;
import org.institute.alumni.service.AiHelper;
import org.institute.alumni.service.PlatformService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

/**
 * The three tiers: the platform team (super admin), an institution's admins with the privileges they were
 * given, and alumni. Each test signs in as a real seeded account, because scope and privileges are read
 * from the account itself.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class HierarchyTest {

    static final String SUPER = "super@teambytes.example";
    static final String YIT_ADMIN = "admin@alumni.example";
    static final String SCHOOL_ADMIN = "school.admin@alumni.example";
    static final String ALUMNA = "ananya.rao@alumni.example";

    @Autowired WebApplicationContext context;
    @Autowired UserDetailsService users;
    @Autowired UserAccountRepository accounts;
    @Autowired AlumnusRepository alumni;
    @Autowired InstitutionRepository institutions;
    @Autowired ReunionRepository reunions;
    @Autowired PlatformService platform;
    @Autowired PasswordEncoder encoder;
    @Autowired AiHelper ai;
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

    @Test
    void onlyTheSuperAdminReachesTheConsole() throws Exception {
        mvc.perform(get("/super")).andExpect(status().is3xxRedirection());
        mvc.perform(get("/super").with(as(ALUMNA))).andExpect(status().isForbidden());
        mvc.perform(get("/super").with(as(YIT_ADMIN))).andExpect(status().isForbidden());
        mvc.perform(get("/super").with(as(SUPER))).andExpect(status().isOk())
                .andExpect(content().string(containsString("Sunrise Public School")));
        mvc.perform(get("/admin").with(as(ALUMNA))).andExpect(status().isForbidden());
    }

    @Test
    void anAdminOpensOnlyWhatTheirPrivilegesAllow() throws Exception {
        // The school admin was given members, posts and events: no money, no reports.
        mvc.perform(get("/admin").with(as(SCHOOL_ADMIN))).andExpect(status().isOk())
                .andExpect(content().string(containsString("Sunrise Public School")));
        mvc.perform(get("/admin/reunions").with(as(SCHOOL_ADMIN))).andExpect(status().isOk());
        mvc.perform(get("/admin/funds").with(as(SCHOOL_ADMIN))).andExpect(status().isForbidden());
        mvc.perform(get("/admin/insights").with(as(SCHOOL_ADMIN))).andExpect(status().isForbidden());
        mvc.perform(get("/admin/export/alumni.csv").with(as(SCHOOL_ADMIN))).andExpect(status().isForbidden());
        // The main college's admin holds every privilege, but the home page figures are the platform's.
        mvc.perform(get("/admin/funds").with(as(YIT_ADMIN))).andExpect(status().isOk());
        mvc.perform(get("/admin/figures").with(as(YIT_ADMIN))).andExpect(status().isForbidden());
        mvc.perform(get("/admin/figures").with(as(SUPER))).andExpect(status().isOk());
    }

    @Test
    void aPrivilegeChangeAppliesAtOnceAndASuspendedAdminIsShutOut() throws Exception {
        UserAccount school = accounts.findByEmailIgnoreCase(SCHOOL_ADMIN).orElseThrow();
        RequestPostProcessor signedIn = as(SCHOOL_ADMIN);

        platform.setPrivileges(school.getId(), EnumSet.of(Privilege.MEMBERS, Privilege.MONEY));
        mvc.perform(get("/admin/funds").with(signedIn)).andExpect(status().isOk());
        mvc.perform(get("/admin/reunions").with(signedIn)).andExpect(status().isForbidden());

        platform.toggleAdmin(school.getId());
        mvc.perform(get("/admin").with(signedIn)).andExpect(status().isForbidden());
    }

    @Test
    void anAdminDecidesOnlyTheirOwnInstitutionsRegistrations() throws Exception {
        Alumnus yitWaiting = alumni.findByApprovedFalseAndInstitutionOrderByCreatedAtDesc(institution("YIT")).get(0);
        Alumnus schoolWaiting = alumni.findByApprovedFalseAndInstitutionOrderByCreatedAtDesc(institution("SPS")).get(0);

        mvc.perform(get("/admin").with(as(SCHOOL_ADMIN)))
                .andExpect(content().string(containsString(schoolWaiting.getFullName())))
                .andExpect(content().string(not(containsString(yitWaiting.getFullName()))));
        mvc.perform(post("/admin/registrations/" + yitWaiting.getId() + "/approve").with(csrf()).with(as(SCHOOL_ADMIN)))
                .andExpect(status().isForbidden());
        assertThat(alumni.findById(yitWaiting.getId()).orElseThrow().isApproved()).isFalse();

        mvc.perform(post("/admin/registrations/" + schoolWaiting.getId() + "/approve").with(csrf()).with(as(SCHOOL_ADMIN)))
                .andExpect(status().is3xxRedirection());
        assertThat(alumni.findById(schoolWaiting.getId()).orElseThrow().isApproved()).isTrue();

        // The super admin may decide anywhere.
        mvc.perform(post("/admin/registrations/" + yitWaiting.getId() + "/approve").with(csrf()).with(as(SUPER)))
                .andExpect(status().is3xxRedirection());
    }

    @Test
    void recordsBelongToAnInstitutionAndAFormCannotMoveThem() throws Exception {
        Reunion yitReunion = reunions.findAll().stream().filter(r -> r.getInstitution() != null
                && r.getInstitution().getShortName().equals("YIT")).findFirst().orElseThrow();
        Long school = institution("SPS").getId();

        mvc.perform(get("/admin/reunions/edit").param("id", String.valueOf(yitReunion.getId())).with(as(SCHOOL_ADMIN)))
                .andExpect(status().isForbidden());
        mvc.perform(post("/admin/reunions/save").with(csrf()).with(as(SCHOOL_ADMIN))
                .param("id", String.valueOf(yitReunion.getId())).param("title", "Taken over"))
                .andExpect(status().isForbidden());

        // Its own admin saves it, and tries to slip in another institution and a new institution name.
        mvc.perform(post("/admin/reunions/save").with(csrf()).with(as(YIT_ADMIN))
                .param("id", String.valueOf(yitReunion.getId()))
                .param("institution", String.valueOf(school)).param("institution.name", "Renamed by a form"));
        Reunion after = reunions.findById(yitReunion.getId()).orElseThrow();
        assertThat(after.getInstitution().getShortName()).isEqualTo("YIT");
        assertThat(institution("YIT").getName()).isNotEqualTo("Renamed by a form");
        assertThat(after.getTitle()).isNotEqualTo("Taken over");
    }

    @Test
    void theSuperAdminAddsAnInstitutionWithItsAdminAndThePasswordIsOnlyStoredHashed() throws Exception {
        mvc.perform(post("/super/institutions").with(csrf()).with(as(SUPER))
                .param("name", "Narmada College of Science").param("shortName", "ncs").param("kind", "COLLEGE")
                .param("city", "Jabalpur").param("state", "Madhya Pradesh")
                .param("adminEmail", "office@ncs.example").param("privileges", "MEMBERS", "REPORTS"))
                .andExpect(status().is3xxRedirection());

        Institution made = institution("NCS");
        UserAccount admin = accounts.findByEmailIgnoreCase("office@ncs.example").orElseThrow();
        assertThat(admin.getRole()).isEqualTo(Role.ADMIN);
        assertThat(admin.getInstitution().getId()).isEqualTo(made.getId());
        assertThat(admin.getPrivileges()).containsExactlyInAnyOrder(Privilege.MEMBERS, Privilege.REPORTS);
        assertThat(admin.getPasswordHash()).startsWith("$2");

        String fresh = platform.resetPassword(admin.getId());
        assertThat(encoder.matches(fresh, accounts.findById(admin.getId()).orElseThrow().getPasswordHash())).isTrue();

        // An institution admin cannot do any of this.
        mvc.perform(post("/super/institutions").with(csrf()).with(as(YIT_ADMIN))
                .param("name", "X").param("shortName", "X").param("adminEmail", "x@x.example"))
                .andExpect(status().isForbidden());
        // And the console never changes a super admin's own login.
        Long superId = accounts.findByEmailIgnoreCase(SUPER).orElseThrow().getId();
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class, () -> platform.toggleAdmin(superId));
    }

    @Test
    void registeringNeedsAnOpenInstitution() throws Exception {
        mvc.perform(get("/register")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Sunrise Public School")));
        mvc.perform(post("/register").with(csrf())
                .param("fullName", "No Institution").param("batchYear", "2015").param("rollNumber", "X/1")
                .param("email", "no.institution@alumni.example").param("city", "Indore").param("country", "India")
                .param("password", "long-enough-123"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Choose your college or school")));
        assertThat(accounts.findByEmailIgnoreCase("no.institution@alumni.example")).isEmpty();
    }

    @Test
    void theHelperFallsBackWithoutAKeyAndKeepsOnlyKnownLinks() throws Exception {
        assertThat(ai.isOn()).isFalse();
        mvc.perform(post("/helper/ask").with(csrf()).contentType("application/json").content("{\"q\":\"jobs?\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.ok").value(false)).andExpect(jsonPath("$.reason").value("off"));
        mvc.perform(post("/helper/ask").contentType("application/json").content("{\"q\":\"jobs?\"}"))
                .andExpect(status().isForbidden());

        assertThat(AiHelper.tidy("Look at the **job board**.\nLINK: /jobs").href()).isEqualTo("/jobs");
        assertThat(AiHelper.tidy("Look at the **job board**.\nLINK: /jobs").text()).isEqualTo("Look at the job board.");
        assertThat(AiHelper.tidy("Go here.\nLINK: /admin/export").href()).isNull();
        assertThat(AiHelper.tidy("   ")).isNull();
    }
}
