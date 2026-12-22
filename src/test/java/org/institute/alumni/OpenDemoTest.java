package org.institute.alumni;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.institute.alumni.config.AccountPrincipal;
import org.institute.alumni.config.GoogleSignIn;
import org.institute.alumni.domain.Alumnus;
import org.institute.alumni.domain.UserAccount;
import org.institute.alumni.repository.AlumnusRepository;
import org.institute.alumni.repository.InstitutionRepository;
import org.institute.alumni.repository.ProgrammeRepository;
import org.institute.alumni.repository.UserAccountRepository;
import org.institute.alumni.service.OtpService;
import org.institute.alumni.service.SignInSettings;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/**
 * The open demo: every number signs in with the demo code, a new number or Google email registers and is let in
 * at once, and the platform team sets all of it from the console. Nothing here calls Fast2SMS or Google.
 */
@SpringBootTest
@ActiveProfiles("test")
@TestPropertySource(properties = "app.demo.open-join=true")
class OpenDemoTest {

    static final String SUPER = "super@teambytes.example";
    static final String YIT_ADMIN = "admin@alumni.example";

    @Autowired WebApplicationContext context;
    @Autowired UserAccountRepository accounts;
    @Autowired AlumnusRepository alumni;
    @Autowired InstitutionRepository institutions;
    @Autowired ProgrammeRepository programmes;
    @Autowired SignInSettings settings;
    MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    @AfterEach
    void putBack() {
        SecurityContextHolder.clearContext();
        for (String name : new String[] {SignInSettings.MODE, SignInSettings.OPEN, SignInSettings.F2S_KEY, SignInSettings.F2S_ROUTE,
                SignInSettings.F2S_OTP_ID, SignInSettings.F2S_SENDER, SignInSettings.F2S_MESSAGE, SignInSettings.GOOGLE_ID,
                SignInSettings.GOOGLE_SECRET}) {
            settings.put(name, null);
        }
    }

    private MockHttpServletRequestBuilder form(MockHttpSession session, String name, String email, String mobile) {
        return post("/register").with(csrf()).session(session)
                .param("fullName", name)
                .param("institutionId", String.valueOf(institutions.findFirstByShortNameIgnoreCase("YIT").orElseThrow().getId()))
                .param("programmeId", String.valueOf(programmes.findByCode("B.Tech").orElseThrow().getId()))
                .param("batchYear", "2016").param("rollNumber", "BT/2016/" + Math.abs(email.hashCode() % 900))
                .param("email", email).param("mobile", mobile)
                .param("city", "Indore").param("country", "India");
    }

    private static AccountPrincipal signedIn(MockHttpSession session) {
        Object context = session.getAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY);
        return context instanceof SecurityContext c && c.getAuthentication() != null
                && c.getAuthentication().getPrincipal() instanceof AccountPrincipal p ? p : null;
    }

    private void remove(String email) {
        accounts.findByEmailIgnoreCase(email).ifPresent(account -> {
            Alumnus who = account.getAlumnus();
            accounts.delete(account);
            if (who != null) {
                alumni.delete(who);
            }
        });
    }

    @Test
    void aNewNumberUsesTheDemoCodeRegistersAndIsSignedInAtOnce() throws Exception {
        MockHttpSession session = new MockHttpSession();
        try {
            mvc.perform(get("/login")).andExpect(status().isOk())
                    .andExpect(content().string(containsString("the code for every number is <strong>123456</strong>")));

            // A number that is on no account is not turned away: it gets the demo code like any other.
            mvc.perform(post("/login/otp").with(csrf()).session(session).param("mobile", "97553 00011"))
                    .andExpect(redirectedUrl("/login/otp"));
            assertThat(session.getAttribute("otpShown")).isEqualTo(OtpService.DEMO_CODE);
            mvc.perform(get("/login/otp").session(session)).andExpect(status().isOk())
                    .andExpect(content().string(containsString("123 456")))
                    .andExpect(content().string(containsString("This number is new here")));

            // A wrong code is still wrong.
            mvc.perform(post("/login/otp/verify").with(csrf()).session(session).param("code", "654321"))
                    .andExpect(redirectedUrl("/login/otp?wrong=4"));
            assertThat(signedIn(session)).isNull();

            // The right one confirms the number and leads to the form, which keeps the number.
            mvc.perform(post("/login/otp/verify").with(csrf()).session(session).param("code", "123456"))
                    .andExpect(redirectedUrl("/register"));
            mvc.perform(get("/register").session(session)).andExpect(status().isOk())
                    .andExpect(content().string(containsString("+919755300011")))
                    .andExpect(content().string(containsString("is confirmed")));

            // The form cannot swap in someone else's number: the confirmed one is what is saved.
            mvc.perform(form(session, "Kavya Demo Joiner", "kavya.joiner@alumni.example", "98888 77777"))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/account"));
            UserAccount made = accounts.findByEmailIgnoreCase("kavya.joiner@alumni.example").orElseThrow();
            assertThat(made.getMobile()).isEqualTo("+919755300011");
            assertThat(made.isEnabled()).isTrue();
            assertThat(signedIn(session)).isNotNull();
            assertThat(signedIn(session).getUsername()).isEqualTo("kavya.joiner@alumni.example");

            // Next time the same number signs straight in.
            MockHttpSession later = new MockHttpSession();
            mvc.perform(post("/login/otp").with(csrf()).session(later).param("mobile", "9755300011"))
                    .andExpect(redirectedUrl("/login/otp"));
            mvc.perform(post("/login/otp/verify").with(csrf()).session(later).param("code", "123 456"))
                    .andExpect(status().is3xxRedirection());
            assertThat(signedIn(later)).isNotNull();
        } finally {
            remove("kavya.joiner@alumni.example");
        }
    }

    @Test
    void aPlainFormStillWaitsForTheOffice() throws Exception {
        MockHttpSession session = new MockHttpSession();
        try {
            mvc.perform(form(session, "Plain Form Person", "plain.form@alumni.example", "").param("password", "a-long-password-1"))
                    .andExpect(redirectedUrl("/register"));
            assertThat(accounts.findByEmailIgnoreCase("plain.form@alumni.example").orElseThrow().isEnabled()).isFalse();
            assertThat(signedIn(session)).isNull();
        } finally {
            remove("plain.form@alumni.example");
        }
    }

    @Test
    void aGoogleEmailThatIsNewRegistersAndIsSignedInAtOnce() throws Exception {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(GoogleSignIn.SIGNUP, new GoogleSignIn.Signup("gauri.google@alumni.example", "Gauri Google"));
        try {
            // Whatever email the form sends, the one Google confirmed is used.
            mvc.perform(form(session, "Gauri Google", "someone.else@alumni.example", ""))
                    .andExpect(redirectedUrl("/account"));
            assertThat(accounts.findByEmailIgnoreCase("someone.else@alumni.example")).isEmpty();
            assertThat(accounts.findByEmailIgnoreCase("gauri.google@alumni.example").orElseThrow().isEnabled()).isTrue();
            assertThat(signedIn(session).getUsername()).isEqualTo("gauri.google@alumni.example");
        } finally {
            remove("gauri.google@alumni.example");
        }
    }

    @Test
    void aNumberOnAnOfficeLoginNeverSignsInByCode() throws Exception {
        UserAccount admin = accounts.findByEmailIgnoreCase(YIT_ADMIN).orElseThrow();
        admin.setMobile("+919755300099");
        accounts.saveAndFlush(admin);
        try {
            MockHttpSession session = new MockHttpSession();
            mvc.perform(post("/login/otp").with(csrf()).session(session).param("mobile", "97553 00099"))
                    .andExpect(redirectedUrl("/login?otp=unknown"));
            assertThat(session.getAttribute("otpShown")).isNull();
        } finally {
            admin.setMobile(null);
            accounts.saveAndFlush(admin);
        }
    }

    @Test
    void onlyThePlatformTeamOpensTheSetUpAndItsChoicesTakeEffectAtOnce() throws Exception {
        mvc.perform(get("/super/signin")).andExpect(status().is3xxRedirection());
        mvc.perform(get("/super/signin").with(user(new AccountPrincipal(accounts.findByEmailIgnoreCase(YIT_ADMIN).orElseThrow()))))
                .andExpect(status().isForbidden());
        var platform = user(new AccountPrincipal(accounts.findByEmailIgnoreCase(SUPER).orElseThrow()));
        mvc.perform(get("/super/signin").with(platform)).andExpect(status().isOk())
                .andExpect(content().string(containsString("Sign-in set-up")))
                .andExpect(content().string(containsString("Demo code 123456")));

        // Real SMS cannot be chosen before there is a service to send it.
        mvc.perform(post("/super/signin/code").with(csrf()).with(platform).param("mode", "SMS").param("open", "1"))
                .andExpect(redirectedUrl("/super/signin#sms"));
        assertThat(settings.mode()).isEqualTo(OtpService.Mode.DEMO);

        // New people no longer let in at once: an unknown number is turned away again.
        mvc.perform(post("/super/signin/code").with(csrf()).with(platform).param("mode", "DEMO"))
                .andExpect(redirectedUrl("/super/signin"));
        assertThat(settings.openJoin()).isFalse();
        mvc.perform(post("/login/otp").with(csrf()).session(new MockHttpSession()).param("mobile", "97553 00012"))
                .andExpect(redirectedUrl("/login?otp=unknown"));

        // Switched off: nobody is given a code.
        mvc.perform(post("/super/signin/code").with(csrf()).with(platform).param("mode", "OFF"))
                .andExpect(redirectedUrl("/super/signin"));
        mvc.perform(post("/login/otp").with(csrf()).session(new MockHttpSession()).param("mobile", "55501 02012"))
                .andExpect(redirectedUrl("/login?otp=off"));

        // An institution admin cannot change any of it.
        mvc.perform(post("/super/signin/code").with(csrf())
                        .with(user(new AccountPrincipal(accounts.findByEmailIgnoreCase(YIT_ADMIN).orElseThrow()))).param("mode", "DEMO"))
                .andExpect(status().isForbidden());
        assertThat(settings.mode()).isEqualTo(OtpService.Mode.OFF);
    }

    @Test
    void aSavedKeyMakesRealSmsPossibleAndIsNeverShownAgain() throws Exception {
        var platform = user(new AccountPrincipal(accounts.findByEmailIgnoreCase(SUPER).orElseThrow()));
        String key = "f2sTestKeyNotARealOne0123456789";
        mvc.perform(post("/super/signin/fast2sms").with(csrf()).with(platform).param("key", key).param("route", "QUICK"))
                .andExpect(redirectedUrl("/super/signin#sms"));
        assertThat(settings.fast2smsReady()).isTrue();
        mvc.perform(get("/super/signin").with(platform)).andExpect(status().isOk())
                .andExpect(content().string(containsString("A key is saved. It is not shown again.")))
                .andExpect(content().string(not(containsString(key))));

        // With the key there, real SMS can be chosen, and the demo code stops being shown.
        mvc.perform(post("/super/signin/code").with(csrf()).with(platform).param("mode", "SMS").param("open", "1"))
                .andExpect(redirectedUrl("/super/signin"));
        assertThat(settings.mode()).isEqualTo(OtpService.Mode.SMS);
        mvc.perform(get("/login")).andExpect(content().string(not(containsString("123456"))));

        // A key with a space in it, or a route that does not exist, is refused and changes nothing.
        mvc.perform(post("/super/signin/fast2sms").with(csrf()).with(platform).param("key", "two words").param("route", "QUICK"))
                .andExpect(redirectedUrl("/super/signin#sms"));
        assertThat(settings.fast2smsKey()).isEqualTo(key);

        // Removing the key puts real SMS out of reach, and the site does not fall back to the demo code by itself.
        mvc.perform(post("/super/signin/fast2sms").with(csrf()).with(platform).param("removeKey", "1").param("route", "QUICK"))
                .andExpect(redirectedUrl("/super/signin#sms"));
        assertThat(settings.fast2smsReady()).isFalse();
        assertThat(settings.mode()).isEqualTo(OtpService.Mode.OFF);
    }

    @Test
    void googleIsOffUntilAClientIsSavedAndThenTheButtonLeadsToGoogle() throws Exception {
        var platform = user(new AccountPrincipal(accounts.findByEmailIgnoreCase(SUPER).orElseThrow()));
        mvc.perform(get("/oauth2/authorization/google")).andExpect(redirectedUrl("/login?google=off"));

        String secret = "GOCSPX-test-secret-not-a-real-one";
        mvc.perform(post("/super/signin/google").with(csrf()).with(platform)
                        .param("clientId", "not-a-google-client-id").param("clientSecret", secret))
                .andExpect(redirectedUrl("/super/signin#google"));
        assertThat(settings.googleReady()).isFalse();

        mvc.perform(post("/super/signin/google").with(csrf()).with(platform)
                        .param("clientId", "1234567890-abcdef.apps.googleusercontent.com").param("clientSecret", secret))
                .andExpect(redirectedUrl("/super/signin#google"));
        assertThat(settings.googleReady()).isTrue();

        // The page tells the team the return address to give Google, and never shows the secret.
        mvc.perform(get("/super/signin").with(platform)).andExpect(status().isOk())
                .andExpect(content().string(containsString("/login/oauth2/code/google")))
                .andExpect(content().string(containsString("A secret is saved. It is not shown again.")))
                .andExpect(content().string(not(containsString(secret))));

        // No restart: the button now goes to Google with this client and this site's return address.
        mvc.perform(get("/oauth2/authorization/google")).andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", startsWith("https://accounts.google.com/o/oauth2/v2/auth")))
                .andExpect(header().string("Location", containsString("client_id=1234567890-abcdef.apps.googleusercontent.com")))
                .andExpect(header().string("Location", containsString("login/oauth2/code/google")))
                .andExpect(header().string("Location", not(containsString(secret))));

        mvc.perform(post("/super/signin/google").with(csrf()).with(platform).param("remove", "1"))
                .andExpect(redirectedUrl("/super/signin#google"));
        mvc.perform(get("/oauth2/authorization/google")).andExpect(redirectedUrl("/login?google=off"));
    }
}
