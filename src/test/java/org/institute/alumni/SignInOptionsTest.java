package org.institute.alumni;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;
import org.institute.alumni.config.AccountPrincipal;
import org.institute.alumni.config.GoogleSignIn;
import org.institute.alumni.config.Phones;
import org.institute.alumni.domain.UserAccount;
import org.institute.alumni.repository.InstitutionRepository;
import org.institute.alumni.repository.ProgrammeRepository;
import org.institute.alumni.repository.UserAccountRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

/**
 * The three ways in: email and password, mobile number and password, and Google. Google is not called here;
 * the tests hand the site what Google would have confirmed and check what the site does with it.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class SignInOptionsTest {

    static final String ALUMNA = "ananya.rao@alumni.example";
    static final String ALUMNA_PASSWORD = "plaza-alumna-2012";
    static final String ALUMNA_MOBILE = "55501 02012";
    static final String SUPER = "super@teambytes.example";
    static final String WAITING = "tanvi.kelkar@alumni.example";

    @Autowired WebApplicationContext context;
    @Autowired UserDetailsService users;
    @Autowired UserAccountRepository accounts;
    @Autowired InstitutionRepository institutions;
    @Autowired ProgrammeRepository programmes;
    @Autowired PasswordEncoder encoder;
    @Autowired GoogleSignIn google;
    MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    @AfterEach
    void signOut() {
        SecurityContextHolder.clearContext();
    }

    // ------------------------------------------------------------ mobile number

    @Test
    void aNumberIsReadTheSameHoweverItIsTyped() {
        for (String typed : List.of("98765 43210", "+91 98765-43210", "098765 43210", "91 98765 43210", "(98765) 43210")) {
            assertThat(Phones.normalise(typed)).as(typed).isEqualTo("+919876543210");
        }
        assertThat(Phones.normalise("+44 7700 900123")).isEqualTo("+447700900123");
        assertThat(Phones.pretty("+919876543210")).isEqualTo("+91 98765 43210");
        for (String wrong : List.of("", "   ", "12345", "98765 4321o", "someone@alumni.example", "+12")) {
            assertThat(Phones.normalise(wrong)).as(wrong).isNull();
        }
    }

    @Test
    void aMemberSignsInWithTheMobileNumberAndTheSamePassword() throws Exception {
        for (String typed : List.of(ALUMNA_MOBILE, "+91 55501 02012", "05550102012")) {
            mvc.perform(formLogin("/login").userParameter("email").user(typed).password(ALUMNA_PASSWORD))
                    .andExpect(authenticated().withUsername(ALUMNA))
                    .andExpect(redirectedUrl("/account"));
        }
        mvc.perform(formLogin("/login").userParameter("email").user(ALUMNA_MOBILE).password("not-her-password"))
                .andExpect(unauthenticated()).andExpect(redirectedUrl("/login?error"));
        mvc.perform(formLogin("/login").userParameter("email").user("55501 02013").password(ALUMNA_PASSWORD))
                .andExpect(unauthenticated()).andExpect(redirectedUrl("/login?error"));
        mvc.perform(formLogin("/login").userParameter("email").user(ALUMNA).password(ALUMNA_PASSWORD))
                .andExpect(authenticated().withUsername(ALUMNA));
    }

    private MockHttpServletRequestBuilder registration(String email, String mobile, String password) {
        return post("/register").with(csrf())
                .param("fullName", "Ritika Bhosale")
                .param("institutionId", String.valueOf(institutions.findFirstByShortNameIgnoreCase("YIT").orElseThrow().getId()))
                .param("programmeId", String.valueOf(programmes.findByCode("B.Tech").orElseThrow().getId()))
                .param("batchYear", "2015").param("rollNumber", "BT/2015/031")
                .param("email", email).param("mobile", mobile)
                .param("city", "Nashik").param("country", "India")
                .param("password", password);
    }

    @Test
    void registeringWithAMobileNumberMakesItAWayToSignIn() throws Exception {
        mvc.perform(registration("ritika.bhosale@alumni.example", "12ab", "a-long-password-1"))
                .andExpect(status().isOk()).andExpect(content().string(containsString("10-digit mobile number")));
        mvc.perform(registration("ritika.bhosale@alumni.example", ALUMNA_MOBILE, "a-long-password-1"))
                .andExpect(status().isOk()).andExpect(content().string(containsString("already a registration with this mobile number")));
        mvc.perform(registration("ritika.bhosale@alumni.example", "51234 00077", ""))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Choose a password")));
        mvc.perform(registration("ritika.bhosale@alumni.example", "51234 00077", "short"))
                .andExpect(status().isOk()).andExpect(content().string(containsString("at least 10 characters")));

        mvc.perform(registration("ritika.bhosale@alumni.example", "51234 00077", "a-long-password-1"))
                .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/register"));
        UserAccount account = accounts.findByMobile("+915123400077").orElseThrow();
        assertThat(account.getEmail()).isEqualTo("ritika.bhosale@alumni.example");
        assertThat(account.getAlumnus().getPhone()).isEqualTo("+91 51234 00077");

        // Still waiting for the office, whichever way she tries to sign in.
        mvc.perform(formLogin("/login").userParameter("email").user("51234 00077").password("a-long-password-1"))
                .andExpect(unauthenticated()).andExpect(redirectedUrl("/login?pending"));
        account.setEnabled(true);
        accounts.saveAndFlush(account);
        mvc.perform(formLogin("/login").userParameter("email").user("51234 00077").password("a-long-password-1"))
                .andExpect(authenticated().withUsername("ritika.bhosale@alumni.example"));
    }

    @Test
    void theProfilePhoneIsTheSignInNumberAndCannotBeSomeoneElses() throws Exception {
        UserAccount other = accounts.findByEmailIgnoreCase(WAITING).orElseThrow();
        other.setMobile("+915123400099");
        accounts.saveAndFlush(other);

        MockHttpServletRequestBuilder save = post("/account").with(csrf()).with(user(users.loadUserByUsername(ALUMNA)))
                .param("city", "Bengaluru").param("country", "India");
        mvc.perform(save.param("phone", "51234 00099"))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Another member already signs in with this number")));
        assertThat(accounts.findByEmailIgnoreCase(ALUMNA).orElseThrow().getMobile()).isEqualTo("+915550102012");

        mvc.perform(post("/account").with(csrf()).with(user(users.loadUserByUsername(ALUMNA)))
                .param("city", "Bengaluru").param("country", "India").param("phone", "51234 00055"))
                .andExpect(status().is3xxRedirection());
        assertThat(accounts.findByEmailIgnoreCase(ALUMNA).orElseThrow().getMobile()).isEqualTo("+915123400055");
        mvc.perform(formLogin("/login").userParameter("email").user("51234 00055").password(ALUMNA_PASSWORD))
                .andExpect(authenticated().withUsername(ALUMNA));
        mvc.perform(formLogin("/login").userParameter("email").user(ALUMNA_MOBILE).password(ALUMNA_PASSWORD))
                .andExpect(unauthenticated());
    }

    // ------------------------------------------------------------ Google

    /** What the site is handed once Google has confirmed a visitor. */
    private OAuth2AuthenticationToken fromGoogle(String email, boolean verified) {
        List<SimpleGrantedAuthority> authorities = List.of(new SimpleGrantedAuthority("OAUTH2_USER"));
        DefaultOAuth2User person = new DefaultOAuth2User(authorities,
                Map.of("sub", "1029384756", "email", email, "email_verified", verified, "name", "Meenal Trivedi"), "sub");
        return new OAuth2AuthenticationToken(person, authorities, "google");
    }

    private static Object signedIn(MockHttpServletRequest request) {
        Object context = request.getSession().getAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY);
        return context instanceof SecurityContext c && c.getAuthentication() != null ? c.getAuthentication().getPrincipal() : null;
    }

    @Test
    void googleSignsInAnApprovedMemberAsTheirOwnAccount() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();
        google.onAuthenticationSuccess(request, response, fromGoogle("Ananya.Rao@alumni.example", true));

        assertThat(response.getRedirectedUrl()).isEqualTo("/account");
        assertThat(signedIn(request)).isInstanceOfSatisfying(AccountPrincipal.class, p -> {
            assertThat(p.getUsername()).isEqualTo(ALUMNA);
            assertThat(p.isAdmin()).isFalse();
        });
    }

    @Test
    void googleDoesNotSignInAnyoneItShouldNot() throws Exception {
        // An email Google has not confirmed.
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();
        google.onAuthenticationSuccess(request, response, fromGoogle(ALUMNA, false));
        assertThat(response.getRedirectedUrl()).isEqualTo("/login?google=unverified");
        assertThat(signedIn(request)).isNull();

        // The platform team's login: password only.
        request = new MockHttpServletRequest();
        response = new MockHttpServletResponse();
        google.onAuthenticationSuccess(request, response, fromGoogle(SUPER, true));
        assertThat(response.getRedirectedUrl()).isEqualTo("/login?google=password");
        assertThat(signedIn(request)).isNull();

        // A registration the office has not approved yet.
        request = new MockHttpServletRequest();
        response = new MockHttpServletResponse();
        google.onAuthenticationSuccess(request, response, fromGoogle(WAITING, true));
        assertThat(response.getRedirectedUrl()).isEqualTo("/login?pending");
        assertThat(signedIn(request)).isNull();

        // Someone who is not registered: sent to the form, not signed in.
        request = new MockHttpServletRequest();
        response = new MockHttpServletResponse();
        google.onAuthenticationSuccess(request, response, fromGoogle("Meenal.Trivedi@gmail.example", true));
        assertThat(response.getRedirectedUrl()).isEqualTo("/register");
        assertThat(signedIn(request)).isNull();
        assertThat(request.getSession().getAttribute(GoogleSignIn.SIGNUP))
                .isEqualTo(new GoogleSignIn.Signup("meenal.trivedi@gmail.example", "Meenal Trivedi"));
    }

    @Test
    void registeringAfterGoogleKeepsTheConfirmedEmailAndNeedsNoPassword() throws Exception {
        GoogleSignIn.Signup confirmed = new GoogleSignIn.Signup("meenal.trivedi@gmail.example", "Meenal Trivedi");

        mvc.perform(get("/register").sessionAttr(GoogleSignIn.SIGNUP, confirmed))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Google confirmed")))
                .andExpect(content().string(containsString("value=\"meenal.trivedi@gmail.example\" readonly")))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("name=\"password\""))));

        // The form claims another email and sends no password: the email Google confirmed is the one stored.
        mvc.perform(registration("someone.else@alumni.example", "", "").sessionAttr(GoogleSignIn.SIGNUP, confirmed))
                .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/register"));
        assertThat(accounts.findByEmailIgnoreCase("someone.else@alumni.example")).isEmpty();
        UserAccount account = accounts.findByEmailIgnoreCase("meenal.trivedi@gmail.example").orElseThrow();
        assertThat(account.isEnabled()).isFalse();
        assertThat(encoder.matches("", account.getPasswordHash())).isFalse();

        // Once the office approves, Google signs her in.
        account.setEnabled(true);
        accounts.saveAndFlush(account);
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();
        google.onAuthenticationSuccess(request, response, fromGoogle("meenal.trivedi@gmail.example", true));
        assertThat(response.getRedirectedUrl()).isEqualTo("/account");
        assertThat(signedIn(request)).isInstanceOf(AccountPrincipal.class);
    }

    @Test
    void theSignInPageOffersAllThreeWays() throws Exception {
        mvc.perform(get("/login")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Continue with Google")))
                .andExpect(content().string(containsString("data-kind=\"mobile\"")))
                .andExpect(content().string(containsString("Register as alumni")));
        // No Google client has been given to the app in tests: the button says so, and there is nothing to call.
        mvc.perform(get("/login").param("google", "off")).andExpect(status().isOk())
                .andExpect(content().string(containsString("not switched on for this site yet")));
        mvc.perform(get("/oauth2/authorization/google")).andExpect(status().isNotFound());
        mvc.perform(get("/register")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Register faster with Google")))
                .andExpect(content().string(containsString("name=\"mobile\"")));
    }
}
