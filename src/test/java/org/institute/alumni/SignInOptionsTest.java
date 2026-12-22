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
import org.institute.alumni.config.AppProperties;
import org.institute.alumni.service.CodeSender;
import org.institute.alumni.service.OtpService;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpSession;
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
 * The three ways in: email and password, mobile number and a code, and Google. Google is not called here;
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
    @Autowired AppProperties props;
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

    /** Asks for a code for the number and returns the code the demo shows on the screen. */
    private String codeFor(MockHttpSession session, String typed) throws Exception {
        mvc.perform(post("/login/otp").with(csrf()).session(session).param("mobile", typed))
                .andExpect(redirectedUrl("/login/otp"));
        String code = (String) session.getAttribute("otpShown");
        assertThat(code).matches("[0-9]{6}");
        return code;
    }

    private static String not(String code) {
        return code.equals("000000") ? "000001" : "000000";
    }

    private UserAccount withMobile(String email, String mobile) {
        UserAccount account = accounts.findByEmailIgnoreCase(email).orElseThrow();
        account.setMobile(mobile);
        return accounts.saveAndFlush(account);
    }

    @Test
    void aMemberSignsInWithACodeSentToTheMobileNumberAndNoPassword() throws Exception {
        MockHttpSession session = new MockHttpSession();
        String code = codeFor(session, ALUMNA_MOBILE);

        // The page shows the demo code, and only the last four digits of the number.
        mvc.perform(get("/login/otp").session(session)).andExpect(status().isOk())
                .andExpect(content().string(containsString("Demo mode")))
                .andExpect(content().string(containsString(code.substring(0, 3) + " " + code.substring(3))))
                .andExpect(content().string(containsString("2012")))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("55501"))));

        mvc.perform(post("/login/otp/verify").with(csrf()).session(session).param("code", not(code)))
                .andExpect(unauthenticated()).andExpect(redirectedUrl("/login/otp?wrong=4"));
        mvc.perform(post("/login/otp/verify").with(csrf()).session(session).param("code", code))
                .andExpect(authenticated().withUsername(ALUMNA)).andExpect(redirectedUrl("/account"));

        // A code works once, and the password sign-in does not take a mobile number.
        MockHttpSession second = new MockHttpSession();
        second.setAttribute("otpMobile", "+915550102012");
        mvc.perform(post("/login/otp/verify").with(csrf()).session(second).param("code", code))
                .andExpect(unauthenticated()).andExpect(redirectedUrl("/login/otp?spent"));
        mvc.perform(formLogin("/login").userParameter("email").user(ALUMNA_MOBILE).password(ALUMNA_PASSWORD))
                .andExpect(unauthenticated()).andExpect(redirectedUrl("/login?error"));
        mvc.perform(formLogin("/login").userParameter("email").user(ALUMNA).password(ALUMNA_PASSWORD))
                .andExpect(authenticated().withUsername(ALUMNA));
    }

    @Test
    void aCodeIsVoidAfterFiveWrongTriesAndCannotBeAskedForAgainAtOnce() throws Exception {
        withMobile(ALUMNA, "+915123400021");
        MockHttpSession session = new MockHttpSession();
        String code = codeFor(session, "51234 00021");

        for (int left = 4; left >= 1; left--) {
            mvc.perform(post("/login/otp/verify").with(csrf()).session(session).param("code", not(code)))
                    .andExpect(redirectedUrl("/login/otp?wrong=" + left));
        }
        mvc.perform(post("/login/otp/verify").with(csrf()).session(session).param("code", not(code)))
                .andExpect(redirectedUrl("/login/otp?spent"));
        // Even the right code is no use now.
        mvc.perform(post("/login/otp/verify").with(csrf()).session(session).param("code", code))
                .andExpect(unauthenticated()).andExpect(redirectedUrl("/login/otp?spent"));
        // In the demo nothing is sent, so a new code can be asked for at once.
        mvc.perform(post("/login/otp/again").with(csrf()).session(session))
                .andExpect(redirectedUrl("/login/otp"));
    }

    @Test
    void realMessagesAreRationedByNumberAndByWhoAsks() {
        withMobile(ALUMNA, "+915123400061");
        CodeSender phone = new CodeSender() {
            @Override public boolean isOn() { return true; }
            @Override public boolean sendCode(String mobile, String code) { return true; }
        };
        // A number is not sent a second code within half a minute.
        OtpService service = new OtpService(accounts, phone, props);
        assertThat(service.ask("+915123400061", "198.51.100.7").how()).isEqualTo(OtpService.Sent.SMS);
        assertThat(service.ask("+915123400061", "198.51.100.7").how()).isEqualTo(OtpService.Sent.TOO_SOON);

        // One address cannot keep asking, whatever it does in between.
        OtpService busy = new OtpService(accounts, phone, props);
        for (int i = 0; i < 8; i++) {
            busy.ask("+915123400061", "198.51.100.9");
        }
        assertThat(busy.ask("+915123400061", "198.51.100.9").how()).isEqualTo(OtpService.Sent.TOO_MANY);
        // Another address is not shut out with it: there only the number's own half minute applies.
        assertThat(busy.ask("+915123400061", "198.51.100.10").how()).isEqualTo(OtpService.Sent.TOO_SOON);
    }

    @Test
    void aCodeGoesOnlyToAMembersOwnNumber() throws Exception {
        // Not a number at all, and a number nobody has.
        mvc.perform(post("/login/otp").with(csrf()).param("mobile", "12ab"))
                .andExpect(redirectedUrl("/login?otp=number"));
        mvc.perform(post("/login/otp").with(csrf()).param("mobile", "51234 00098"))
                .andExpect(redirectedUrl("/login?otp=unknown"));
        // An admin login is not open to a code, even if a number were ever put on it.
        withMobile("admin@alumni.example", "+915123400031");
        MockHttpSession session = new MockHttpSession();
        mvc.perform(post("/login/otp").with(csrf()).session(session).param("mobile", "51234 00031"))
                .andExpect(redirectedUrl("/login?otp=unknown"));
        assertThat(session.getAttribute("otpShown")).isNull();
        // Without the session that asked, there is nothing to verify.
        mvc.perform(post("/login/otp/verify").with(csrf()).param("code", "123456"))
                .andExpect(unauthenticated()).andExpect(redirectedUrl("/login"));
        // The forms are protected like every other form.
        mvc.perform(post("/login/otp").param("mobile", ALUMNA_MOBILE)).andExpect(status().isForbidden());
    }

    @Test
    void aRightCodeDoesNotOpenARegistrationThatIsStillWaiting() throws Exception {
        withMobile(WAITING, "+915123400041");
        MockHttpSession session = new MockHttpSession();
        String code = codeFor(session, "51234 00041");
        mvc.perform(post("/login/otp/verify").with(csrf()).session(session).param("code", code))
                .andExpect(unauthenticated()).andExpect(redirectedUrl("/login?pending"));
    }

    @Test
    void withAnSmsServiceTheCodeGoesToThePhoneAndIsNeverShown() {
        withMobile(ALUMNA, "+915123400051");
        List<String> sent = new java.util.ArrayList<>();
        CodeSender phone = new CodeSender() {
            @Override public boolean isOn() { return true; }
            @Override public boolean sendCode(String mobile, String code) { sent.add(mobile + " " + code); return true; }
        };
        OtpService service = new OtpService(accounts, phone, props);

        OtpService.Asked asked = service.ask("+915123400051");
        assertThat(asked.how()).isEqualTo(OtpService.Sent.SMS);
        assertThat(asked.code()).isNull();
        assertThat(service.isOnScreen()).isFalse();
        assertThat(sent).hasSize(1);
        assertThat(sent.get(0)).matches("\\+915123400051 [0-9]{6}");
        String code = sent.get(0).substring(sent.get(0).length() - 6);
        assertThat(service.check("+915123400051", code).result()).isEqualTo(OtpService.Check.RIGHT);

        // A number that is on no account is sent nothing.
        assertThat(service.ask("+915123400052").how()).isEqualTo(OtpService.Sent.UNKNOWN);
        assertThat(sent).hasSize(1);

        // When the service refuses, the member is told, and nothing is shown.
        CodeSender down = new CodeSender() {
            @Override public boolean isOn() { return true; }
            @Override public boolean sendCode(String mobile, String code) { return false; }
        };
        OtpService.Asked failed = new OtpService(accounts, down, props).ask("+915123400051");
        assertThat(failed.how()).isEqualTo(OtpService.Sent.FAILED);
        assertThat(failed.code()).isNull();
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
        mvc.perform(registration("ritika.bhosale@alumni.example", "", ""))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Choose a password, or give a mobile number")));
        mvc.perform(registration("ritika.bhosale@alumni.example", "51234 00077", "short"))
                .andExpect(status().isOk()).andExpect(content().string(containsString("at least 10 characters")));

        // A mobile number and no password: she will sign in with a code.
        mvc.perform(registration("ritika.bhosale@alumni.example", "51234 00077", ""))
                .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/register"));
        UserAccount account = accounts.findByMobile("+915123400077").orElseThrow();
        assertThat(account.getEmail()).isEqualTo("ritika.bhosale@alumni.example");
        assertThat(account.getAlumnus().getPhone()).isEqualTo("+91 51234 00077");
        assertThat(encoder.matches("", account.getPasswordHash())).isFalse();

        // Once the office approves, the code signs her in.
        account.setEnabled(true);
        accounts.saveAndFlush(account);
        MockHttpSession session = new MockHttpSession();
        String code = codeFor(session, "51234 00077");
        mvc.perform(post("/login/otp/verify").with(csrf()).session(session).param("code", code))
                .andExpect(authenticated().withUsername("ritika.bhosale@alumni.example"));
    }

    @Test
    void theProfilePhoneIsTheSignInNumberAndCannotBeSomeoneElses() throws Exception {
        withMobile(WAITING, "+915123400099");

        mvc.perform(post("/account").with(csrf()).with(user(users.loadUserByUsername(ALUMNA)))
                .param("city", "Bengaluru").param("country", "India").param("phone", "51234 00099"))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Another member already signs in with this number")));
        assertThat(accounts.findByEmailIgnoreCase(ALUMNA).orElseThrow().getMobile()).isEqualTo("+915550102012");

        mvc.perform(post("/account").with(csrf()).with(user(users.loadUserByUsername(ALUMNA)))
                .param("city", "Bengaluru").param("country", "India").param("phone", "51234 00055"))
                .andExpect(status().is3xxRedirection());
        assertThat(accounts.findByEmailIgnoreCase(ALUMNA).orElseThrow().getMobile()).isEqualTo("+915123400055");

        // The new number gets a code; the old one is no longer anybody's.
        MockHttpSession session = new MockHttpSession();
        String code = codeFor(session, "51234 00055");
        mvc.perform(post("/login/otp/verify").with(csrf()).session(session).param("code", code))
                .andExpect(authenticated().withUsername(ALUMNA));
        mvc.perform(post("/login/otp").with(csrf()).param("mobile", "55501 02013"))
                .andExpect(redirectedUrl("/login?otp=unknown"));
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
                .andExpect(content().string(containsString("action=\"/login/otp\"")))
                .andExpect(content().string(containsString("Send the code")))
                .andExpect(content().string(containsString("Register as alumni")));
        // No Google client has been given to the app in tests: the button says so, and there is nothing to call.
        mvc.perform(get("/login").param("google", "off")).andExpect(status().isOk())
                .andExpect(content().string(containsString("not switched on for this site yet")));
        // The address the button would use leads back to that message, not to Google and not to an error.
        mvc.perform(get("/oauth2/authorization/google")).andExpect(redirectedUrl("/login?google=off"));
        mvc.perform(get("/register")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Register faster")))
                .andExpect(content().string(containsString("The alumni office still checks every registration")))
                .andExpect(content().string(containsString("name=\"mobile\"")));
    }
}
