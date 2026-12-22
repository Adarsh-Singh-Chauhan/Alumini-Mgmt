package org.institute.alumni;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import org.institute.alumni.domain.Institution;
import org.institute.alumni.repository.AlumnusRepository;
import org.institute.alumni.repository.InstitutionRepository;
import org.institute.alumni.service.Charts;
import org.institute.alumni.service.InsightsService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

/** The reports: an institution's admin counts only their own members; the platform team counts everyone or one institution. */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class InsightsTest {

    static final String SUPER = "super@teambytes.example";
    static final String YIT_ADMIN = "admin@alumni.example";
    static final String DCE_ADMIN = "dce.admin@alumni.example";

    @Autowired WebApplicationContext context;
    @Autowired UserDetailsService users;
    @Autowired InstitutionRepository institutions;
    @Autowired AlumnusRepository alumni;
    @Autowired InsightsService insights;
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
    void aReportCountsOnlyTheInstitutionItIsFor() {
        Institution yit = institution("YIT");
        Institution dce = institution("DCE");
        InsightsService.Report all = insights.report(null);
        InsightsService.Report one = insights.report(yit);
        InsightsService.Report small = insights.report(dce);

        assertThat(all.members).isEqualTo(alumni.countByApprovedTrue());
        assertThat(one.members).isEqualTo(alumni.countByApprovedTrueAndInstitution(yit));
        assertThat(small.members).isEqualTo(alumni.countByApprovedTrueAndInstitution(dce));
        assertThat(one.members).isLessThan(all.members);
        assertThat(one.members + small.members).isLessThanOrEqualTo(all.members);

        // Each breakdown adds up to no more than the members it describes.
        assertThat(one.byDecade.columns.stream().mapToLong(c -> c.value).sum()).isEqualTo(one.members);
        assertThat(one.byProgramme.stream().mapToLong(b -> b.value).sum()).isLessThanOrEqualTo(one.members);
        // The platform view draws one line for each institution; one institution's view draws a single line.
        assertThat(all.joining.series).hasSize((int) institutions.count());
        assertThat(one.joining.series).hasSize(1);
        assertThat(all.platform).isTrue();
        assertThat(one.platform).isFalse();
        assertThat(all.institutions).extracting(row -> row.shortName).contains("YIT", "DCE");
    }

    @Test
    void thePageShowsAnAdminTheirOwnInstitutionWhateverTheAddressSays() throws Exception {
        Long dce = institution("DCE").getId();
        mvc.perform(get("/admin/insights").with(as(YIT_ADMIN))).andExpect(status().isOk())
                .andExpect(content().string(containsString("Showing <strong>Your Institute of Technology</strong>")))
                .andExpect(content().string(not(containsString("Institutions side by side"))));
        // Asking for another institution changes nothing for an admin.
        mvc.perform(get("/admin/insights").param("institution", String.valueOf(dce)).with(as(YIT_ADMIN))).andExpect(status().isOk())
                .andExpect(content().string(containsString("Showing <strong>Your Institute of Technology</strong>")));
        mvc.perform(get("/admin/insights").with(as(DCE_ADMIN))).andExpect(status().isOk())
                .andExpect(content().string(containsString("Showing <strong>Deccan College of Engineering</strong>")));

        mvc.perform(get("/admin/insights").with(as(SUPER))).andExpect(status().isOk())
                .andExpect(content().string(containsString("Showing <strong>All institutions</strong>")))
                .andExpect(content().string(containsString("Institutions side by side")));
        mvc.perform(get("/admin/insights").param("institution", String.valueOf(dce)).with(as(SUPER))).andExpect(status().isOk())
                .andExpect(content().string(containsString("Showing <strong>Deccan College of Engineering</strong>")));
        mvc.perform(get("/super/analytics").param("institution", String.valueOf(dce)).with(as(SUPER)))
                .andExpect(redirectedUrl("/admin/insights?institution=" + dce));
        mvc.perform(get("/super/analytics").with(as(YIT_ADMIN))).andExpect(status().isForbidden());
    }

    @Test
    void chartScalesEndOnARoundNumberAboveTheData() {
        assertThat(Charts.ceiling(0)).isGreaterThan(0);
        assertThat(Charts.ceiling(3)).isEqualTo(4);
        assertThat(Charts.ceiling(37)).isEqualTo(40);
        assertThat(Charts.ceiling(130)).isEqualTo(200);
        for (long n : new long[] {1, 7, 19, 99, 100, 101, 999, 4321}) {
            assertThat(Charts.ceiling(n)).isGreaterThanOrEqualTo(n);
        }

        Charts.ColumnChart chart = Charts.columns(List.of("1990s", "2000s"), List.of(10L, 40L), String::valueOf);
        assertThat(chart.columns).hasSize(2);
        assertThat(chart.total).isEqualTo(50);
        // The taller column is drawn taller, and neither runs past the top of the plot.
        assertThat(chart.columns.get(1).height).isGreaterThan(chart.columns.get(0).height);
        assertThat(chart.columns.get(1).height).isLessThanOrEqualTo(100.0);
        assertThat(Charts.columns(List.of(), List.of(), String::valueOf).isEmpty()).isTrue();
    }
}
