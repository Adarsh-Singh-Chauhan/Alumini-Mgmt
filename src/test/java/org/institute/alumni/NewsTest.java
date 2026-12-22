package org.institute.alumni;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import org.institute.alumni.domain.ToolEntry;
import org.institute.alumni.repository.ToolEntryRepository;
import org.institute.alumni.service.NewsDesk;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/** The news on the home page: what it shows, how it keeps up to date, and what it leaves out. */
@SpringBootTest
@ActiveProfiles("test")
class NewsTest {

    @Autowired WebApplicationContext context;
    @Autowired NewsDesk desk;
    @Autowired ToolEntryRepository entries;
    MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        desk.forget();
    }

    private ToolEntry story(String title, boolean approved) {
        ToolEntry e = new ToolEntry();
        e.setTool("milestones");
        e.setTitle(title);
        e.setBody("A story written for the test.");
        e.setTag("Chapters");
        e.setPlace("Nagpur");
        e.setPhoto("library");
        e.setAuthorName("Alumni office");
        e.setApproved(approved);
        e.setCreatedAt(LocalDateTime.now());
        return entries.save(e);
    }

    @Test
    void theHomePageCarriesTheNewsAndSaysWhereToAskForMore() throws Exception {
        mvc.perform(get("/")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Alumni news from across India")))
                .andExpect(content().string(containsString("data-feed=\"/news/latest.json\"")))
                .andExpect(content().string(containsString("Story of the day")))
                .andExpect(content().string(containsString("Alumni portfolios")));
    }

    @Test
    void anyoneCanReadTheFeedAndItIsNeverKept() throws Exception {
        mvc.perform(get("/news/latest.json")).andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", containsString("no-store")))
                .andExpect(jsonPath("$.today").isNotEmpty())
                .andExpect(jsonPath("$.stories.length()").value(12))
                .andExpect(jsonPath("$.stories[0].title").isNotEmpty())
                .andExpect(jsonPath("$.stories[0].img").value(containsString("/img/")))
                .andExpect(jsonPath("$.facts[?(@.key == 'jobs')].href").value("/jobs"));
    }

    @Test
    void oneStoryADayIsPutFirstAndOnlyOne() {
        NewsDesk.Feed feed = desk.feed();
        assertEquals(1, feed.stories().stream().filter(s -> "Story of the day".equals(s.flag())).count());
    }

    @Test
    void aStoryTheOfficePassesLeadsTheFeedAndOneStillWaitingIsLeftOut() {
        ToolEntry waiting = story("A story the office has not read yet", false);
        ToolEntry passed = story("Nagpur alumni open a reading room", true);
        try {
            desk.forget();
            NewsDesk.Feed feed = desk.feed();
            assertEquals("Nagpur alumni open a reading room", feed.stories().get(0).title());
            assertEquals("Just now", feed.stories().get(0).ago());
            assertFalse(feed.stories().stream().anyMatch(s -> s.title().equals("A story the office has not read yet")));
        } finally {
            entries.delete(waiting);
            entries.delete(passed);
            desk.forget();
        }
    }

    @Test
    void manyReadersAtOnceAreServedFromOneReading() {
        NewsDesk.Feed first = desk.feed();
        ToolEntry later = story("Posted a moment after the first reading", true);
        try {
            assertTrue(first == desk.feed(), "the feed is read once for readers who ask within a few seconds of each other");
        } finally {
            entries.delete(later);
            desk.forget();
        }
    }
}
