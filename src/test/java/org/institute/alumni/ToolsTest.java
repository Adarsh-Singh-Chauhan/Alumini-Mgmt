package org.institute.alumni;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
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

/** The tool shelf, the phone demo and the phone layout surviving a form. */
@SpringBootTest
@ActiveProfiles("test")
class ToolsTest {

    @Autowired WebApplicationContext context;
    MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    @Test
    void visitorsSeeThirtyToolsTheFiveOfficeToolsStayHidden() throws Exception {
        String page = mvc.perform(get("/tools")).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        org.junit.jupiter.api.Assertions.assertEquals(30, page.split("class=\"tool tool--", -1).length - 1);
    }

    @Test
    void theOfficeListsRefuseAlumniPosts() throws Exception {
        mvc.perform(post("/tools/expense-ledger").with(csrf()).with(user("someone@alumni.example").roles("ALUMNUS"))
                .param("title", "Tea").param("body", "For the meet").param("amount", "500").param("direction", "out"))
                .andExpect(status().isForbidden());
    }

    @Test
    void visitorsAreAskedToSignInAndComeBack() throws Exception {
        mvc.perform(get("/tools/polls")).andExpect(status().isOk())
                .andExpect(content().string(containsString("/tools/polls/join")));
        mvc.perform(get("/tools/polls/join")).andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", containsString("/login")));
    }

    @Test
    void inThePhoneARedirectKeepsThePhoneLayout() throws Exception {
        org.junit.jupiter.api.Assertions.assertEquals("/login?embed=1", org.institute.alumni.config.EmbedFilter.keep("/login"));
        org.junit.jupiter.api.Assertions.assertEquals("/tools/polls?embed=1#e2", org.institute.alumni.config.EmbedFilter.keep("/tools/polls#e2"));
        org.junit.jupiter.api.Assertions.assertEquals("/a?b=1&embed=1", org.institute.alumni.config.EmbedFilter.keep("/a?b=1"));
        org.junit.jupiter.api.Assertions.assertEquals("https://elsewhere.example/", org.institute.alumni.config.EmbedFilter.keep("https://elsewhere.example/"));
    }

    @Test
    void theAppPreviewHasALivePhoneACodeToScanAndThreeSizes() throws Exception {
        mvc.perform(get("/phone")).andExpect(status().isOk())
                .andExpect(content().string(containsString("data-preview")))
                .andExpect(content().string(containsString("class=\"qr__code\"")))
                .andExpect(content().string(containsString("value=\"393x852\"")))
                .andExpect(content().string(containsString("value=\"360x780\"")))
                .andExpect(content().string(containsString("value=\"412x915\"")))
                .andExpect(content().string(not(containsString("class=\"hand"))));
        mvc.perform(get("/")).andExpect(status().isOk())
                .andExpect(content().string(not(containsString("class=\"hand"))))
                .andExpect(content().string(not(containsString("tabbar__main"))));
    }

    @Test
    void theHelperIsOnEveryPageButNotInsideThePhone() throws Exception {
        mvc.perform(get("/jobs")).andExpect(content().string(containsString("data-helper")));
        mvc.perform(get("/jobs").param("embed", "1")).andExpect(content().string(not(containsString("data-helper"))));
    }
}
