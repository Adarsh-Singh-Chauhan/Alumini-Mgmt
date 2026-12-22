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

import java.util.List;
import org.institute.alumni.config.Features;
import org.institute.alumni.domain.Alumnus;
import org.institute.alumni.domain.CustomField;
import org.institute.alumni.domain.Institution;
import org.institute.alumni.repository.AlumnusRepository;
import org.institute.alumni.repository.CustomAnswerRepository;
import org.institute.alumni.repository.InstitutionRepository;
import org.institute.alumni.repository.ProgrammeRepository;
import org.institute.alumni.service.CustomFields;
import org.institute.alumni.service.RegistrationService;
import org.institute.alumni.service.ToolMaker;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.transaction.AfterTransaction;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

/**
 * What the platform team sets up for one institution: its details, the sections its people get, the questions
 * it asks its own alumni, and tools made from the console.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class SetupTest {

    static final String SUPER = "super@teambytes.example";
    static final String YIT_ADMIN = "admin@alumni.example";
    static final String SCHOOL_ADMIN = "school.admin@alumni.example";
    static final String ALUMNA = "ananya.rao@alumni.example";

    @Autowired WebApplicationContext context;
    @Autowired UserDetailsService users;
    @Autowired InstitutionRepository institutions;
    @Autowired AlumnusRepository alumni;
    @Autowired ProgrammeRepository programmes;
    @Autowired CustomAnswerRepository answers;
    @Autowired CustomFields fields;
    @Autowired RegistrationService registration;
    @Autowired ToolMaker maker;
    @Autowired Features features;
    MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    /** The tool shelf is kept in memory: once a test's changes are rolled back, read it again from the database. */
    @AfterTransaction
    void shelfAsStored() {
        maker.reload();
    }

    private RequestPostProcessor as(String email) {
        return user(users.loadUserByUsername(email));
    }

    private Institution institution(String shortName) {
        return institutions.findFirstByShortNameIgnoreCase(shortName).orElseThrow();
    }

    private MockHttpServletRequestBuilder registrationFor(Institution i, String email) {
        return post("/register").with(csrf())
                .param("fullName", "Tara Menon").param("institutionId", String.valueOf(i.getId()))
                .param("programmeId", String.valueOf(programmes.findAllByOrderByCodeAsc().get(0).getId()))
                .param("batchYear", "2015").param("rollNumber", "T/2015/077").param("email", email)
                .param("city", "Kochi").param("country", "India").param("password", "a-long-enough-password");
    }

    @Test
    void onlyTheSuperAdminSetsAnInstitutionUp() throws Exception {
        Long yit = institution("YIT").getId();
        mvc.perform(get("/super/institutions/" + yit + "/setup")).andExpect(status().is3xxRedirection());
        mvc.perform(get("/super/institutions/" + yit + "/setup").with(as(ALUMNA))).andExpect(status().isForbidden());
        mvc.perform(get("/super/institutions/" + yit + "/setup").with(as(YIT_ADMIN))).andExpect(status().isForbidden());
        mvc.perform(get("/super/features").with(as(YIT_ADMIN))).andExpect(status().isForbidden());
        mvc.perform(post("/super/institutions/" + yit + "/details").with(csrf()).with(as(YIT_ADMIN))
                .param("name", "Taken over").param("shortName", "TO").param("kind", "COLLEGE")).andExpect(status().isForbidden());
        mvc.perform(post("/super/features").with(csrf()).with(as(YIT_ADMIN)).param("name", "Mine")).andExpect(status().isForbidden());
        assertThat(institution("YIT").getName()).isNotEqualTo("Taken over");

        mvc.perform(get("/super/institutions/" + yit + "/setup").with(as(SUPER))).andExpect(status().isOk())
                .andExpect(content().string(containsString("Fields of its own")))
                .andExpect(content().string(containsString("Jobs and referrals")));
        mvc.perform(get("/super/features").with(as(SUPER))).andExpect(status().isOk())
                .andExpect(content().string(containsString("Make a tool")));
    }

    @Test
    void theSuperAdminChangesAnInstitutionsDetails() throws Exception {
        Institution sps = institution("SPS");
        mvc.perform(post("/super/institutions/" + sps.getId() + "/details").with(csrf()).with(as(SUPER))
                .param("name", "Sunrise Public School, Indore").param("shortName", "SPSI").param("kind", "SCHOOL")
                .param("city", "Indore").param("state", "Madhya Pradesh").param("welcome", "Welcome back to the Sunrise family."))
                .andExpect(status().is3xxRedirection());
        Institution changed = institutions.findById(sps.getId()).orElseThrow();
        assertThat(changed.getName()).isEqualTo("Sunrise Public School, Indore");
        assertThat(changed.getShortName()).isEqualTo("SPSI");
        assertThat(changed.getWelcome()).isEqualTo("Welcome back to the Sunrise family.");
        // The line is shown to people registering with that school.
        mvc.perform(get("/register")).andExpect(content().string(containsString("Welcome back to the Sunrise family.")));

        // A short name another institution uses is refused, and nothing changes.
        mvc.perform(post("/super/institutions/" + sps.getId() + "/details").with(csrf()).with(as(SUPER))
                .param("name", "Something else").param("shortName", "yit").param("kind", "SCHOOL"))
                .andExpect(status().is3xxRedirection());
        assertThat(institutions.findById(sps.getId()).orElseThrow().getName()).isEqualTo("Sunrise Public School, Indore");
    }

    @Test
    void aSectionSwitchedOffIsGoneForThatInstitutionOnly() throws Exception {
        Long yit = institution("YIT").getId();
        MockHttpServletRequestBuilder save = post("/super/institutions/" + yit + "/features").with(csrf()).with(as(SUPER));
        for (Features.Feature feature : features.all()) {
            if (!feature.key().equals("jobs") && !feature.key().equals("polls")) {
                save.param("on", feature.key());
            }
        }
        mvc.perform(save).andExpect(status().is3xxRedirection());
        assertThat(institution("YIT").getOff()).containsExactly("jobs", "polls");

        // Its members and its admin do not get the section, in the page or in the menus.
        mvc.perform(get("/jobs").with(as(ALUMNA))).andExpect(status().isForbidden())
                .andExpect(content().string(containsString("is switched off for")));
        mvc.perform(get("/tools/polls").with(as(ALUMNA))).andExpect(status().isForbidden());
        mvc.perform(get("/jobs").with(as(YIT_ADMIN))).andExpect(status().isForbidden());
        mvc.perform(get("/tools").with(as(ALUMNA))).andExpect(status().isOk())
                .andExpect(content().string(not(containsString("Jobs and referrals"))))
                .andExpect(content().string(containsString("Mentorship")));
        mvc.perform(post("/tools/polls/1/vote").with(csrf()).with(as(ALUMNA)).param("option", "1")).andExpect(status().isForbidden());

        // Everyone else still has it: another institution, the platform team, and visitors.
        mvc.perform(get("/jobs").with(as(SCHOOL_ADMIN))).andExpect(status().isOk());
        mvc.perform(get("/jobs").with(as(SUPER))).andExpect(status().isOk());
        mvc.perform(get("/jobs")).andExpect(status().isOk());
        mvc.perform(get("/tools").with(as(SCHOOL_ADMIN))).andExpect(content().string(containsString("Jobs and referrals")));

        // Ticking everything again brings it back.
        MockHttpServletRequestBuilder all = post("/super/institutions/" + yit + "/features").with(csrf()).with(as(SUPER));
        features.all().forEach(feature -> all.param("on", feature.key()));
        mvc.perform(all).andExpect(status().is3xxRedirection());
        mvc.perform(get("/jobs").with(as(ALUMNA))).andExpect(status().isOk());
    }

    @Test
    void anInstitutionsOwnQuestionIsAskedCheckedShownAndExported() throws Exception {
        Institution yit = institution("YIT");
        mvc.perform(post("/super/institutions/" + yit.getId() + "/fields").with(csrf()).with(as(SUPER))
                .param("label", "Hostel block").param("type", "CHOICE").param("choices", "Block A\nBlock B")
                .param("required", "true").param("atRegistration", "true"))
                .andExpect(status().is3xxRedirection());
        List<CustomField> made = fields.all(yit);
        assertThat(made).hasSize(1);
        String input = made.get(0).getInputName();

        // A list with fewer than two choices is not a list.
        mvc.perform(post("/super/institutions/" + yit.getId() + "/fields").with(csrf()).with(as(SUPER))
                .param("label", "House").param("type", "CHOICE").param("choices", "Only one"))
                .andExpect(status().is3xxRedirection());
        assertThat(fields.all(yit)).hasSize(1);

        mvc.perform(get("/register")).andExpect(content().string(containsString("Hostel block")));
        long before = alumni.count();

        // Required: no answer, no registration. An answer that is not on the list is refused too.
        mvc.perform(registrationFor(yit, "tara.menon@alumni.example")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Please answer this")));
        mvc.perform(registrationFor(yit, "tara.menon@alumni.example").param(input, "Block Z")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Choose one from the list")));
        assertThat(alumni.count()).isEqualTo(before);

        // Another institution does not ask it.
        mvc.perform(registrationFor(institution("SPS"), "tara.school@alumni.example")).andExpect(status().is3xxRedirection());

        mvc.perform(registrationFor(yit, "tara.menon@alumni.example").param(input, "Block B")).andExpect(status().is3xxRedirection());
        Alumnus tara = alumni.findFirstByEmailIgnoreCase("tara.menon@alumni.example").orElseThrow();
        assertThat(answers.findByAlumnus(tara)).extracting(a -> a.getText()).containsExactly("Block B");

        // The office reads the answer beside the registration, and gets it as a column of the export.
        mvc.perform(get("/admin").with(as(YIT_ADMIN))).andExpect(content().string(containsString("More answers")))
                .andExpect(content().string(containsString("Block B")));
        registration.approve(tara.getId());
        String csv = mvc.perform(get("/admin/export/alumni.csv").with(as(YIT_ADMIN))).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(csv.lines().findFirst().orElseThrow()).endsWith(",\"Hostel block\"");
        assertThat(csv.lines().filter(line -> line.contains("Tara Menon")).findFirst().orElseThrow()).endsWith(",\"Block B\"");
        // The platform team's export names the institution beside each such column.
        mvc.perform(get("/admin/export/alumni.csv").with(as(SUPER))).andExpect(content().string(containsString("\"Hostel block (YIT)\"")));

        // A registration turned away takes its answers with it.
        mvc.perform(registrationFor(yit, "second.tara@alumni.example").param(input, "Block A").param("rollNumber", "T/2015/078"))
                .andExpect(status().is3xxRedirection());
        Alumnus second = alumni.findFirstByEmailIgnoreCase("second.tara@alumni.example").orElseThrow();
        registration.reject(second.getId());
        assertThat(alumni.findFirstByEmailIgnoreCase("second.tara@alumni.example")).isEmpty();
    }

    @Test
    void aMemberAnswersOnTheAccountPageAndChoosesNothingAboutWhoSeesIt() throws Exception {
        Institution yit = institution("YIT");
        CustomField shown = fields.add(yit, "Favourite mess dish", CustomField.Type.TEXT, false, null, null, false, true);
        CustomField hidden = fields.add(yit, "Passport number on file", CustomField.Type.YES_NO, false, null, null, false, false);
        Alumnus ananya = alumni.findFirstByEmailIgnoreCase(ALUMNA).orElseThrow();

        mvc.perform(get("/account").with(as(ALUMNA))).andExpect(status().isOk())
                .andExpect(content().string(containsString("Favourite mess dish")));
        mvc.perform(post("/account").with(csrf()).with(as(ALUMNA)).param("city", "Bengaluru").param("country", "India")
                .param(shown.getInputName(), "Poha on Sundays").param(hidden.getInputName(), "maybe"))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Choose yes or no")));
        mvc.perform(post("/account").with(csrf()).with(as(ALUMNA)).param("city", "Bengaluru").param("country", "India")
                .param(shown.getInputName(), "Poha on Sundays").param(hidden.getInputName(), "yes"))
                .andExpect(status().is3xxRedirection());

        // The member and her own office see both answers; other signed-in alumni only the one marked for the profile.
        mvc.perform(get("/alumni/" + ananya.getId()).with(as(ALUMNA))).andExpect(content().string(containsString("Poha on Sundays")))
                .andExpect(content().string(containsString("Passport number on file")));
        mvc.perform(get("/alumni/" + ananya.getId()).with(as(YIT_ADMIN))).andExpect(content().string(containsString("Passport number on file")));
        mvc.perform(get("/alumni/" + ananya.getId()).with(as(SCHOOL_ADMIN))).andExpect(content().string(containsString("Poha on Sundays")))
                .andExpect(content().string(not(containsString("Passport number on file"))));
        mvc.perform(get("/alumni/" + ananya.getId())).andExpect(content().string(not(containsString("Poha on Sundays"))));

        // Emptying an answer removes it; a field that has answers is switched off when removed, not deleted.
        mvc.perform(post("/account").with(csrf()).with(as(ALUMNA)).param("city", "Bengaluru").param("country", "India")
                .param(shown.getInputName(), "").param(hidden.getInputName(), "yes"))
                .andExpect(status().is3xxRedirection());
        assertThat(answers.findByAlumnus(ananya)).extracting(a -> a.getText()).containsExactly("Yes");
        mvc.perform(post("/super/fields/" + hidden.getId() + "/remove").with(csrf()).with(as(SUPER))).andExpect(status().is3xxRedirection());
        assertThat(fields.find(hidden.getId()).isActive()).isFalse();
        mvc.perform(post("/super/fields/" + shown.getId() + "/remove").with(csrf()).with(as(SUPER))).andExpect(status().is3xxRedirection());
        assertThat(fields.all(yit)).extracting(CustomField::getLabel).containsExactly("Passport number on file");
    }

    @Test
    void aToolMadeInTheConsoleWorksLikeTheBuiltInOnes() throws Exception {
        mvc.perform(post("/super/features").with(csrf()).with(as(SUPER)).param("name", "Placement stories").param("kind", "BOARD")
                .param("who", "OPEN").param("blurb", "How alumni found their first job.").param("icon", "briefcase").param("tint", "green")
                .param("noun", "story")).andExpect(status().is3xxRedirection());
        assertThat(maker.all()).extracting(t -> t.getKey()).containsExactly("placement-stories");

        mvc.perform(get("/tools")).andExpect(content().string(containsString("Placement stories")));
        mvc.perform(get("/tools/placement-stories")).andExpect(status().isOk())
                .andExpect(content().string(containsString("How alumni found their first job.")));
        mvc.perform(post("/tools/placement-stories").with(csrf()).with(as(ALUMNA))
                .param("title", "Campus to a compiler team").param("body", "Three rounds, one whiteboard."))
                .andExpect(status().is3xxRedirection());
        mvc.perform(get("/tools/placement-stories")).andExpect(content().string(containsString("Campus to a compiler team")));

        // A name that would land on an existing tool's address is refused.
        mvc.perform(post("/super/features").with(csrf()).with(as(SUPER)).param("name", "Polls")).andExpect(status().is3xxRedirection());
        mvc.perform(post("/super/features").with(csrf()).with(as(SUPER)).param("name", "Placement Stories!")).andExpect(status().is3xxRedirection());
        assertThat(maker.all()).hasSize(1);

        // A tool for one institution is for its people only.
        Institution sps = institution("SPS");
        mvc.perform(post("/super/features").with(csrf()).with(as(SUPER)).param("name", "School houses").param("kind", "THREAD")
                .param("who", "OFFICE").param("onlyFor", String.valueOf(sps.getId()))).andExpect(status().is3xxRedirection());
        mvc.perform(get("/tools/school-houses").with(as(SCHOOL_ADMIN))).andExpect(status().isOk());
        mvc.perform(get("/tools/school-houses").with(as(SUPER))).andExpect(status().isOk());
        mvc.perform(get("/tools/school-houses").with(as(ALUMNA))).andExpect(status().isForbidden());
        mvc.perform(get("/tools/school-houses")).andExpect(status().isForbidden());
        mvc.perform(get("/tools").with(as(ALUMNA))).andExpect(content().string(not(containsString("School houses"))));
        mvc.perform(get("/tools").with(as(SCHOOL_ADMIN))).andExpect(content().string(containsString("School houses")));

        // Off the shelf: the address answers "not found"; back on, the post is still there.
        Long id = maker.all().get(0).getId();
        mvc.perform(post("/super/features/" + id + "/toggle").with(csrf()).with(as(SUPER))).andExpect(status().is3xxRedirection());
        mvc.perform(get("/tools/placement-stories")).andExpect(status().isNotFound());
        mvc.perform(post("/super/features/" + id + "/toggle").with(csrf()).with(as(SUPER))).andExpect(status().is3xxRedirection());
        mvc.perform(get("/tools/placement-stories")).andExpect(content().string(containsString("Campus to a compiler team")));
    }
}
