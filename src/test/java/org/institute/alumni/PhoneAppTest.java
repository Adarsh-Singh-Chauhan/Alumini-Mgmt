package org.institute.alumni;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/** The site as an app on a phone: what a browser needs before it offers to install it, and what is kept on the phone. */
@SpringBootTest
@ActiveProfiles("test")
class PhoneAppTest {

    @Autowired WebApplicationContext context;
    MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    @Test
    void theManifestSaysItOpensFullScreenAndHasIconsThatExist() throws Exception {
        mvc.perform(get("/manifest.json"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.display").value("standalone"))
                .andExpect(jsonPath("$.start_url").value("/"))
                .andExpect(jsonPath("$.scope").value("/"))
                .andExpect(jsonPath("$.icons[?(@.sizes == '192x192')]").exists())
                .andExpect(jsonPath("$.icons[?(@.sizes == '512x512' && @.purpose == 'maskable')]").exists())
                .andExpect(jsonPath("$.shortcuts.length()").value(4));
        for (String icon : new String[] {"/img/app-192.png", "/img/app-512.png", "/img/app-maskable-512.png"}) {
            mvc.perform(get(icon)).andExpect(status().isOk());
        }
    }

    @Test
    void theWorkerIsServedFromTheTopOfTheSiteAndNeverKeepsAPage() throws Exception {
        String worker = mvc.perform(get("/sw.js"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        // A page is always asked from the server; the only page it may hand back by itself is the offline one.
        assertTrue(worker.contains("request.mode === 'navigate'"), "pages are handled apart from files");
        assertTrue(worker.contains("fetch(request).catch(function () { return caches.match('/offline.html'); })"),
                "a page comes from the server, and the offline page stands in only when the network is gone");
        // What it keeps at the start is a fixed list of public files, with no page of the site among them.
        assertTrue(worker.contains("var FIRST = ['/offline.html', '/img/app-192.png', '/img/teambytes-mark.png', '/img/favicon.png'];"));
        // Beyond that list it keeps only stylesheets, scripts and pictures, and only on a plain GET.
        assertTrue(worker.contains("if (request.method !== 'GET') { return; }"));
        assertTrue(worker.contains("/^\\/(css|js)\\//.test(url.pathname)"));
        assertTrue(worker.contains("/^\\/img\\//.test(url.pathname)"));
        assertFalse(worker.contains("/account"), "no member page is named in the worker");
        assertFalse(worker.contains("/admin"), "no office page is named in the worker");
    }

    @Test
    void theOfflinePageStandsAloneAndShowsNothingOfTheSignedInPerson() throws Exception {
        mvc.perform(get("/offline.html").with(user("ananya.rao@alumni.example").roles("ALUMNUS")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("You are offline")))
                .andExpect(content().string(containsString("Try again")))
                .andExpect(content().string(not(containsString("csrf"))))
                .andExpect(content().string(not(containsString("Sign out"))))
                .andExpect(content().string(not(containsString("ananya"))));
    }

    @Test
    void everyPageLinksTheManifestAndOffersToInstall() throws Exception {
        mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("rel=\"manifest\"")))
                .andExpect(content().string(containsString("apple-mobile-web-app-capable")))
                .andExpect(content().string(containsString("data-getapp")))
                .andExpect(content().string(containsString("data-install")))
                .andExpect(content().string(containsString("Put the app on your phone")))
                .andExpect(content().string(containsString("Add to Home Screen")))
                .andExpect(content().string(containsString("data-app-back")))
                .andExpect(content().string(containsString("/js/app")));
        mvc.perform(get("/phone"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Install the app")));
    }

    @Test
    void aPageShownInsideThePhonePreviewCarriesNoInstallOffer() throws Exception {
        mvc.perform(get("/directory").param("embed", "1"))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("data-getapp"))))
                .andExpect(content().string(not(containsString("how-install"))));
    }
}
