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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.EnumSet;
import java.util.Map;
import org.institute.alumni.domain.Institution;
import org.institute.alumni.domain.Privilege;
import org.institute.alumni.domain.Role;
import org.institute.alumni.domain.UserAccount;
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
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

/**
 * An institution's own Logins page: the college or school hands out logins to its members and to the desks
 * under its head of office, and can reach nothing above it or beside it.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class OfficeLoginsTest {

    static final String SUPER = "super@teambytes.example";
    static final String YIT_HEAD = "admin@alumni.example";
    static final String DCE_HEAD = "dce.admin@alumni.example";
    static final String ALUMNA = "ananya.rao@alumni.example";

    @Autowired WebApplicationContext context;
    @Autowired UserDetailsService users;
    @Autowired UserAccountRepository accounts;
    @Autowired InstitutionRepository institutions;
    @Autowired ProgrammeRepository programmes;
    @Autowired PasswordEncoder encoder;
    MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        assertThat(account(YIT_HEAD).getPrivileges()).as("the demo admin is a head of office").containsAll(EnumSet.allOf(Privilege.class));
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

    @SuppressWarnings("unchecked")
    private static String shownPassword(MvcResult result) {
        Map<String, String> credentials = (Map<String, String>) result.getFlashMap().get("credentials");
        assertThat(credentials).as("a password is shown once").isNotNull();
        return credentials.get("password");
    }

    private MockHttpServletRequestBuilder member(String asWho, String email, String name) {
        return post("/admin/logins").with(csrf()).with(as(asWho))
                .param("kind", "ALUMNUS").param("name", name).param("email", email)
                .param("programme", String.valueOf(programmes.findAllByOrderByCodeAsc().get(0).getId()))
                .param("batchYear", "2015").param("city", "Indore");
    }

    private MockHttpServletRequestBuilder desk(String asWho, String kind, String email) {
        return post("/admin/logins").with(csrf()).with(as(asWho)).param("kind", kind).param("email", email);
    }

    @Test
    void anOfficeSeesOnlyTheLoginsOfItsOwnInstitution() throws Exception {
        mvc.perform(get("/admin/logins")).andExpect(status().is3xxRedirection());
        mvc.perform(get("/admin/logins").with(as(ALUMNA))).andExpect(status().isForbidden());

        mvc.perform(get("/admin/logins").with(as(YIT_HEAD))).andExpect(status().isOk())
                .andExpect(content().string(containsString("Who can sign in at YIT")))
                .andExpect(content().string(containsString(">" + YIT_HEAD + "<")))
                .andExpect(content().string(containsString("This is you")))
                .andExpect(content().string(containsString("Make a login")));
        mvc.perform(get("/admin/logins").param("q", "ananya").with(as(YIT_HEAD))).andExpect(status().isOk())
                .andExpect(content().string(containsString(ALUMNA)));
        // Another institution's office, and the platform team, are not there to be found.
        mvc.perform(get("/admin/logins").param("q", "dce.admin").with(as(YIT_HEAD))).andExpect(status().isOk())
                .andExpect(content().string(not(containsString(">" + DCE_HEAD + "<"))))
                .andExpect(content().string(containsString("No login matches")));
        mvc.perform(get("/admin/logins").param("q", "teambytes").with(as(YIT_HEAD))).andExpect(status().isOk())
                .andExpect(content().string(not(containsString(">" + SUPER + "<"))));
        mvc.perform(get("/admin/logins").param("q", "ananya").with(as(DCE_HEAD))).andExpect(status().isOk())
                .andExpect(content().string(not(containsString(ALUMNA))));

        // The platform team is sent to its own page, which covers every institution.
        mvc.perform(get("/admin/logins").with(as(SUPER))).andExpect(redirectedUrl("/super/logins"));
        // The link is in the office menu.
        mvc.perform(get("/admin").with(as(YIT_HEAD))).andExpect(content().string(containsString("href=\"/admin/logins\"")));
    }

    @Test
    void aHeadOfOfficeHandsOutAMemberLoginThatWorksAndStaysInItsInstitution() throws Exception {
        Institution yit = institution("YIT");
        // The form cannot send the login to another institution: that field is not read.
        String pass = shownPassword(mvc.perform(member(YIT_HEAD, "Kabir.Joshi@Example.org", "Kabir Joshi")
                .param("institution", String.valueOf(institution("DCE").getId())))
                .andExpect(status().is3xxRedirection()).andReturn());

        UserAccount made = account("kabir.joshi@example.org");
        assertThat(made.getRole()).isEqualTo(Role.ALUMNUS);
        assertThat(made.isEnabled()).isTrue();
        assertThat(made.getAlumnus().isApproved()).isTrue();
        assertThat(made.getAlumnus().getInstitution().getId()).isEqualTo(yit.getId());
        assertThat(made.getInstitution().getId()).isEqualTo(yit.getId());
        assertThat(encoder.matches(pass, made.getPasswordHash())).isTrue();
        mvc.perform(get("/account").with(as("kabir.joshi@example.org"))).andExpect(status().isOk());
        mvc.perform(get("/admin").with(as("kabir.joshi@example.org"))).andExpect(status().isForbidden());

        // The same email is not handed out twice, and nothing is made from a form with a gap in it.
        mvc.perform(member(YIT_HEAD, "kabir.joshi@example.org", "Kabir Again")).andExpect(status().is3xxRedirection());
        mvc.perform(post("/admin/logins").with(csrf()).with(as(YIT_HEAD)).param("kind", "ALUMNUS").param("email", "no.details@example.org"))
                .andExpect(status().is3xxRedirection());
        assertThat(accounts.existsByEmailIgnoreCase("no.details@example.org")).isFalse();
    }

    @Test
    void aHeadOfOfficeHandsOutDesksBelowItsOwnAndNothingAbove() throws Exception {
        Institution yit = institution("YIT");
        String pass = shownPassword(mvc.perform(desk(YIT_HEAD, "STAFF", "desk@yit.example")).andExpect(status().is3xxRedirection()).andReturn());
        UserAccount made = account("desk@yit.example");
        assertThat(made.getRole()).isEqualTo(Role.ADMIN);
        assertThat(made.getInstitution().getId()).isEqualTo(yit.getId());
        assertThat(made.getPrivileges()).containsExactlyInAnyOrder(Privilege.MEMBERS, Privilege.POSTS);
        assertThat(encoder.matches(pass, made.getPasswordHash())).isTrue();
        mvc.perform(get("/admin").with(as("desk@yit.example"))).andExpect(status().isOk());
        mvc.perform(get("/admin/funds").with(as("desk@yit.example"))).andExpect(status().isForbidden());

        // Not another head of office, and not the platform team: those come from the platform team only.
        mvc.perform(desk(YIT_HEAD, "HEAD", "second.head@yit.example")).andExpect(status().isForbidden());
        mvc.perform(desk(YIT_HEAD, "SUPER", "sneak@yit.example")).andExpect(status().isForbidden());
        assertThat(accounts.existsByEmailIgnoreCase("second.head@yit.example")).isFalse();
        assertThat(accounts.existsByEmailIgnoreCase("sneak@yit.example")).isFalse();
        // The page does not offer them either.
        mvc.perform(get("/admin/logins").with(as(YIT_HEAD))).andExpect(status().isOk())
                .andExpect(content().string(containsString("value=\"STAFF\"")))
                .andExpect(content().string(containsString("value=\"ALUMNUS\"")))
                .andExpect(content().string(not(containsString("value=\"HEAD\""))))
                .andExpect(content().string(not(containsString("value=\"SUPER\""))));
    }

    @Test
    void aDeskWithoutSettingsHandsOutMemberLoginsOnly() throws Exception {
        mvc.perform(desk(YIT_HEAD, "STAFF", "desk@yit.example")).andExpect(status().is3xxRedirection());
        mvc.perform(desk(YIT_HEAD, "EVENTS", "events@yit.example")).andExpect(status().is3xxRedirection());

        // Members and posts: it opens the page, sees members only, and is offered the member kind only.
        mvc.perform(get("/admin/logins").with(as("desk@yit.example"))).andExpect(status().isOk())
                .andExpect(content().string(containsString("value=\"ALUMNUS\"")))
                .andExpect(content().string(not(containsString("value=\"EDITOR\""))))
                .andExpect(content().string(not(containsString("Office desks only"))))
                .andExpect(content().string(not(containsString(">" + YIT_HEAD + "<"))));
        mvc.perform(desk("desk@yit.example", "EDITOR", "editor@yit.example")).andExpect(status().isForbidden());
        assertThat(accounts.existsByEmailIgnoreCase("editor@yit.example")).isFalse();
        mvc.perform(member("desk@yit.example", "isha.verma@example.org", "Isha Verma")).andExpect(status().is3xxRedirection());
        assertThat(account("isha.verma@example.org").getAlumnus().isApproved()).isTrue();
        // It cannot take over the head of office, or the desk beside it.
        String before = account(YIT_HEAD).getPasswordHash();
        mvc.perform(post("/admin/logins/" + account(YIT_HEAD).getId() + "/reset").with(csrf()).with(as("desk@yit.example"))).andExpect(status().isForbidden());
        mvc.perform(post("/admin/logins/" + account("events@yit.example").getId() + "/toggle").with(csrf()).with(as("desk@yit.example"))).andExpect(status().isForbidden());
        assertThat(account(YIT_HEAD).getPasswordHash()).isEqualTo(before);
        assertThat(account("events@yit.example").isEnabled()).isTrue();

        // Reunions and chapters only: no Members privilege, so no Logins page and no member login.
        mvc.perform(get("/admin/logins").with(as("events@yit.example"))).andExpect(status().isForbidden());
        mvc.perform(member("events@yit.example", "nope@example.org", "No One")).andExpect(status().isForbidden());
        assertThat(accounts.existsByEmailIgnoreCase("nope@example.org")).isFalse();
    }

    @Test
    void anOfficeCannotTouchALoginAboveItOrInAnotherInstitution() throws Exception {
        // A second head of office at YIT and a member of DCE, both made by the platform team.
        mvc.perform(post("/super/logins").with(csrf()).with(as(SUPER)).param("kind", "HEAD").param("email", "head.two@yit.example")
                .param("institution", String.valueOf(institution("YIT").getId()))).andExpect(status().is3xxRedirection());
        mvc.perform(post("/super/logins").with(csrf()).with(as(SUPER)).param("kind", "ALUMNUS").param("name", "Dev Menon").param("email", "dev.menon@example.org")
                .param("institution", String.valueOf(institution("DCE").getId()))
                .param("programme", String.valueOf(programmes.findAllByOrderByCodeAsc().get(0).getId())).param("batchYear", "2014").param("city", "Hyderabad"))
                .andExpect(status().is3xxRedirection());

        for (String email : new String[] {SUPER, DCE_HEAD, "dev.menon@example.org", "head.two@yit.example", YIT_HEAD}) {
            UserAccount target = account(email);
            String before = target.getPasswordHash();
            mvc.perform(post("/admin/logins/" + target.getId() + "/reset").with(csrf()).with(as(YIT_HEAD)))
                    .andExpect(status().isForbidden());
            mvc.perform(post("/admin/logins/" + target.getId() + "/toggle").with(csrf()).with(as(YIT_HEAD)))
                    .andExpect(status().isForbidden());
            assertThat(account(email).getPasswordHash()).as("password of " + email).isEqualTo(before);
            assertThat(account(email).isEnabled()).as(email + " still switched on").isTrue();
        }
        // A login that does not exist answers the same way.
        mvc.perform(post("/admin/logins/999999/reset").with(csrf()).with(as(YIT_HEAD))).andExpect(status().isForbidden());
        // The peer shows in the list, without buttons.
        mvc.perform(get("/admin/logins").param("q", "head.two").with(as(YIT_HEAD))).andExpect(status().isOk())
                .andExpect(content().string(containsString("head.two@yit.example")))
                .andExpect(content().string(containsString("Looked after by the platform team")))
                .andExpect(content().string(not(containsString("/admin/logins/" + account("head.two@yit.example").getId() + "/reset"))));
    }

    @Test
    void anOfficeReplacesAPasswordAndSuspendsALoginInsideItsInstitution() throws Exception {
        Long member = account(ALUMNA).getId();
        String pass = shownPassword(mvc.perform(post("/admin/logins/" + member + "/reset").with(csrf()).with(as(YIT_HEAD)))
                .andExpect(status().is3xxRedirection()).andReturn());
        assertThat(encoder.matches(pass, account(ALUMNA).getPasswordHash())).isTrue();
        assertThat(encoder.matches("plaza-alumna-2012", account(ALUMNA).getPasswordHash())).isFalse();

        mvc.perform(post("/admin/logins/" + member + "/toggle").with(csrf()).with(as(YIT_HEAD))).andExpect(status().is3xxRedirection());
        assertThat(account(ALUMNA).isEnabled()).isFalse();
        mvc.perform(post("/admin/logins/" + member + "/toggle").with(csrf()).with(as(YIT_HEAD))).andExpect(status().is3xxRedirection());
        assertThat(account(ALUMNA).isEnabled()).isTrue();

        // A desk it made is below it, so it can replace that password and suspend it too.
        mvc.perform(desk(YIT_HEAD, "EDITOR", "editor@yit.example")).andExpect(status().is3xxRedirection());
        Long editor = account("editor@yit.example").getId();
        String deskPass = shownPassword(mvc.perform(post("/admin/logins/" + editor + "/reset").with(csrf()).with(as(YIT_HEAD))
                .param("back", "/admin/logins?show=desks")).andExpect(redirectedUrl("/admin/logins?show=desks")).andReturn());
        assertThat(encoder.matches(deskPass, account("editor@yit.example").getPasswordHash())).isTrue();
        mvc.perform(post("/admin/logins/" + editor + "/toggle").with(csrf()).with(as(YIT_HEAD))).andExpect(status().is3xxRedirection());
        assertThat(account("editor@yit.example").isEnabled()).isFalse();
        // A "back" address that points off the page is not followed.
        mvc.perform(post("/admin/logins/" + editor + "/toggle").with(csrf()).with(as(YIT_HEAD)).param("back", "https://example.org/"))
                .andExpect(redirectedUrl("/admin/logins"));
    }

    @Test
    void theDashboardIsOnTheFirstPageOfTheConsoleAndOfTheDesk() throws Exception {
        // Five kinds of chart on the first page: a line, a split, columns, ranked bars and meters.
        mvc.perform(get("/super").with(as(SUPER))).andExpect(status().isOk())
                .andExpect(content().string(containsString("id=\"dash-h\"")))
                .andExpect(content().string(containsString("Members joining")))
                .andExpect(content().string(containsString("Share of members by institution")))
                .andExpect(content().string(containsString("class=\"segbar\"")))
                .andExpect(content().string(containsString("Office activity")))
                .andExpect(content().string(containsString("Top cities")))
                .andExpect(content().string(containsString("Approved members who have a login")))
                .andExpect(content().string(containsString("Open the full analysis")));
        mvc.perform(get("/admin").with(as(YIT_HEAD))).andExpect(status().isOk())
                .andExpect(content().string(containsString("id=\"dash-h\"")))
                .andExpect(content().string(containsString("Share of members by programme")))
                .andExpect(content().string(containsString("By decade of graduation")))
                .andExpect(content().string(containsString("Office desks switched on")))
                .andExpect(content().string(not(containsString("Share of members by institution"))));
        // The full analysis has the rest, for both.
        mvc.perform(get("/admin/insights").with(as(YIT_HEAD))).andExpect(status().isOk())
                .andExpect(content().string(containsString("Posts each week")))
                .andExpect(content().string(containsString("Replies by reunion")))
                .andExpect(content().string(containsString("Pledges by fund")))
                .andExpect(content().string(containsString("Share of members by programme")));
        mvc.perform(get("/admin/insights").with(as(SUPER))).andExpect(status().isOk())
                .andExpect(content().string(containsString("Share of members by institution")));
        // A desk without Reports gets the desk without the charts.
        mvc.perform(desk(YIT_HEAD, "STAFF", "desk@yit.example")).andExpect(status().is3xxRedirection());
        mvc.perform(get("/admin").with(as("desk@yit.example"))).andExpect(status().isOk())
                .andExpect(content().string(not(containsString("id=\"dash-h\""))));
    }
}
