package org.institute.alumni;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.institute.alumni.domain.Role;
import org.institute.alumni.domain.UserAccount;
import org.institute.alumni.repository.UserAccountRepository;
import org.institute.alumni.seed.PlatformSeeder;
import org.institute.alumni.service.PlatformService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultMatcher;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

/**
 * The platform team's way back in: the password given in APP_DEMO_SUPER_PASSWORD is put in place at every start,
 * and with no such variable a start changes nothing. Each test calls the step a start runs.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class PlatformLoginTest {

    static final String SUPER = "super@teambytes.example";
    static final String README_PASSWORD = "teambytes-super-2026";
    static final String OWNERS_PASSWORD = "owners-own-password-77";
    static final String ALUMNA = "ananya.rao@alumni.example";
    static final String ALUMNA_PASSWORD = "plaza-alumna-2012";

    @Autowired WebApplicationContext context;
    @Autowired UserAccountRepository accounts;
    @Autowired PlatformSeeder seeder;
    @Autowired PlatformService platform;
    MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    private void signIn(String email, String password, ResultMatcher... expected) throws Exception {
        var result = mvc.perform(formLogin("/login").userParameter("email").user(email).password(password));
        for (ResultMatcher m : expected) {
            result.andExpect(m);
        }
    }

    @Test
    void withNoVariableAStartLeavesTheLoginAlone() throws Exception {
        assertThat(seeder.keepPlatformLogin(SUPER, null)).isFalse();
        signIn(SUPER, README_PASSWORD, authenticated().withUsername(SUPER), redirectedUrl("/super"));
    }

    @Test
    void theVariablePutsTheOwnerBackInAfterALostPasswordAndASuspension() throws Exception {
        UserAccount superAdmin = accounts.findByEmailIgnoreCase(SUPER).orElseThrow();
        platform.resetAnyPassword(superAdmin.getId());
        superAdmin.setEnabled(false);
        accounts.saveAndFlush(superAdmin);
        signIn(SUPER, README_PASSWORD, unauthenticated());

        assertThat(seeder.keepPlatformLogin(SUPER, OWNERS_PASSWORD)).isTrue();

        signIn(SUPER, OWNERS_PASSWORD, authenticated().withUsername(SUPER), redirectedUrl("/super"));
        // The public demo password does not open a site whose owner chose another.
        signIn(SUPER, README_PASSWORD, unauthenticated());
        assertThat(accounts.findByEmailIgnoreCase(SUPER).orElseThrow().isEnabled()).isTrue();
        // A second start with the same variable has nothing to do.
        assertThat(seeder.keepPlatformLogin(SUPER, OWNERS_PASSWORD)).isFalse();
    }

    @Test
    void anEmailThatIsNewBecomesAPlatformLogin() throws Exception {
        long before = accounts.countByRole(Role.SUPER_ADMIN);
        assertThat(seeder.keepPlatformLogin("  Owner@TeamBytes.example ", OWNERS_PASSWORD)).isTrue();

        assertThat(accounts.countByRole(Role.SUPER_ADMIN)).isEqualTo(before + 1);
        signIn("owner@teambytes.example", OWNERS_PASSWORD, authenticated().withRoles("SUPER_ADMIN"), redirectedUrl("/super"));
    }

    @Test
    void aMembersLoginIsNeverTurnedIntoThePlatformLogin() throws Exception {
        assertThat(seeder.keepPlatformLogin(ALUMNA, OWNERS_PASSWORD)).isFalse();

        UserAccount alumna = accounts.findByEmailIgnoreCase(ALUMNA).orElseThrow();
        assertThat(alumna.getRole()).isEqualTo(Role.ALUMNUS);
        signIn(ALUMNA, OWNERS_PASSWORD, unauthenticated());
        signIn(ALUMNA, ALUMNA_PASSWORD, authenticated().withRoles("ALUMNUS"));
    }

    @Test
    void aRefusedSignInSaysHowToCheckWhatWasTyped() throws Exception {
        mvc.perform(get("/login").param("error", ""))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("do not match our records")))
                .andExpect(content().string(containsString("Press the eye in the password box")))
                // The demo's own hint: a hosted site may have other passwords than the README. It names none.
                .andExpect(content().string(containsString("its owner may have given it another password")))
                .andExpect(content().string(not(containsString("teambytes-super-2026"))));
        mvc.perform(get("/login"))
                .andExpect(content().string(not(containsString("Press the eye in the password box"))));
        // The button that shows a typed password is part of the site's script, for every password box.
        mvc.perform(get("/js/site.js"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("reveal__btn")));
    }

    @Test
    void anEmptyVariableIsNotUsedAndNeverMakesALoginWithNoPassword() throws Exception {
        assertThat(seeder.keepPlatformLogin(SUPER, "   ")).isFalse();
        signIn(SUPER, "", unauthenticated());
        signIn(SUPER, "   ", unauthenticated());
        signIn(SUPER, README_PASSWORD, authenticated().withUsername(SUPER));

        // An empty demo password in the settings becomes a random one, not an empty one.
        assertThat(PlatformSeeder.usable("", "APP_DEMO_ADMIN_PASSWORD")).hasSizeGreaterThan(20);
        assertThat(PlatformSeeder.usable(null, "APP_DEMO_ADMIN_PASSWORD")).isNotBlank();
        assertThat(PlatformSeeder.usable("chosen-by-the-owner", "APP_DEMO_ADMIN_PASSWORD")).isEqualTo("chosen-by-the-owner");
    }
}
