package org.institute.alumni;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
@ActiveProfiles("test")
class WebSmokeTest {

    @Autowired WebApplicationContext context;
    MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    @Test
    void homePageShowsTheSeededDesignContent() throws Exception {
        mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Find your batchmates. Stay connected.")))
                .andExpect(content().string(containsString("41,300")))
                .andExpect(content().string(containsString("10 Jan, Koramangala")))
                .andExpect(content().string(containsString("The whole alumni network, in your pocket.")));
    }

    @Test
    void thePhoneNeverShowsAPhoneInsideItself() throws Exception {
        mvc.perform(get("/").param("embed", "1"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("is-embed")))
                .andExpect(content().string(not(containsString("The whole alumni network, in your pocket."))));
    }

    @Test
    void signedOutVisitorsDoNotSeeWhereAlumniWork() throws Exception {
        mvc.perform(get("/directory").param("name", "Meera Krishnan"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Meera Krishnan")))
                .andExpect(content().string(not(containsString("Sahyadri Logistics"))));
    }

    @Test
    void eachFormFieldIsWrittenOnce() throws Exception {
        String page = mvc.perform(get("/reunions/class-of-2001-silver-jubilee")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        org.junit.jupiter.api.Assertions.assertEquals(1, page.split("name=\"email\"", -1).length - 1, "one email field");
        org.junit.jupiter.api.Assertions.assertEquals(1, page.split("type=\"checkbox\"", -1).length - 1, "one checkbox: the hostel room");
    }

    @Test
    void theAdminDeskAsksVisitorsToSignIn() throws Exception {
        mvc.perform(get("/admin")).andExpect(status().is3xxRedirection()).andExpect(header().string("Location", endsWith("/login")));
    }

    @Test
    void formsAreRefusedWithoutACsrfToken() throws Exception {
        mvc.perform(post("/reunions/class-of-2001-silver-jubilee/rsvp").param("name", "A").param("email", "a@alumni.example"))
                .andExpect(status().isForbidden());
    }

    @Test
    void anRsvpWithATokenIsAcceptedAndABadOneIsExplained() throws Exception {
        mvc.perform(post("/reunions/class-of-2001-silver-jubilee/rsvp").with(csrf())
                        .param("name", "Smoke Test").param("email", "smoke.test@alumni.example")
                        .param("attending", "true").param("guests", "1"))
                .andExpect(status().is3xxRedirection());
        mvc.perform(post("/reunions/class-of-2001-silver-jubilee/rsvp").with(csrf())
                        .param("name", "").param("email", "not-an-email").param("attending", "true").param("guests", "9"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Please give your name")))
                .andExpect(content().string(containsString("Up to four guests, please")));
    }

    @Test
    void unknownPagesGetTheFriendlyNotFoundStatus() throws Exception {
        mvc.perform(get("/chapters/atlantis")).andExpect(status().isNotFound());
    }
}

