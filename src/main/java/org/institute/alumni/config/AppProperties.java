package org.institute.alumni.config;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/** Everything under "app" in application.yml: institute identity, demo sign-ins, giving rates. */
@Component
@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private final Institute institute = new Institute();
    private final Demo demo = new Demo();
    private final Giving giving = new Giving();
    private final Google google = new Google();
    private final Sms sms = new Sms();
    private List<Portfolio> portfolios = new ArrayList<>();

    public Institute getInstitute() { return institute; }
    public Demo getDemo() { return demo; }
    public Giving getGiving() { return giving; }
    public Google getGoogle() { return google; }
    public Sms getSms() { return sms; }
    public List<Portfolio> getPortfolios() { return portfolios; }
    public void setPortfolios(List<Portfolio> portfolios) { this.portfolios = portfolios; }

    /** A portfolio site the phone preview can open. Listed in application.yml; leave the list empty to show none. */
    public static class Portfolio {
        private String name;
        private String role;
        private String url;

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getRole() { return role; }
        public void setRole(String role) { this.role = role; }
        public String getUrl() { return url; }
        public void setUrl(String url) { this.url = url; }

        /** The first letters of the first and last name, for the round mark beside the name. */
        public String getInitials() {
            String[] words = name == null ? new String[0] : name.trim().split("\\s+");
            if (words.length == 0 || words[0].isEmpty()) {
                return "";
            }
            String first = words[0].substring(0, 1);
            return (words.length == 1 ? first : first + words[words.length - 1].substring(0, 1)).toUpperCase(java.util.Locale.ROOT);
        }

        /** The address without its scheme, as it is read aloud: example.org. */
        public String getHost() {
            try {
                String host = java.net.URI.create(url).getHost();
                return host == null ? url : host;
            } catch (RuntimeException e) {
                return url;
            }
        }
    }

    public static class Institute {
        private String name = "Your Institute of Technology";
        private String office = "Alumni and External Relations";
        private String shortName = "YIT";
        private String accent = "#C8102E";
        private String crestText = "Crest";

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getOffice() { return office; }
        public void setOffice(String office) { this.office = office; }
        public String getShortName() { return shortName; }
        public void setShortName(String shortName) { this.shortName = shortName; }
        public String getAccent() { return accent; }
        public void setAccent(String accent) { this.accent = accent; }
        public String getCrestText() { return crestText; }
        public void setCrestText(String crestText) { this.crestText = crestText; }
    }

    public static class Demo {
        private String adminEmail;
        private String adminPassword;
        private String alumnusEmail;
        private String alumnusPassword;
        private String superEmail = "super@teambytes.example";
        private String superPassword;
        private String schoolAdminEmail = "school.admin@alumni.example";
        private String schoolAdminPassword;
        private String collegeAdminEmail = "dce.admin@alumni.example";
        private String collegeAdminPassword;
        /** Demo only: with no SMS service connected, show the sign-in code on the screen. */
        private boolean otpOnScreen = false;

        public boolean isOtpOnScreen() { return otpOnScreen; }
        public void setOtpOnScreen(boolean otpOnScreen) { this.otpOnScreen = otpOnScreen; }

        /** Demo only: a mobile number or Google account that is new here registers and is let in at once. */
        private boolean openJoin = false;

        public boolean isOpenJoin() { return openJoin; }
        public void setOpenJoin(boolean openJoin) { this.openJoin = openJoin; }

        public String getCollegeAdminEmail() { return collegeAdminEmail; }
        public void setCollegeAdminEmail(String collegeAdminEmail) { this.collegeAdminEmail = collegeAdminEmail; }
        public String getCollegeAdminPassword() { return collegeAdminPassword; }
        public void setCollegeAdminPassword(String collegeAdminPassword) { this.collegeAdminPassword = collegeAdminPassword; }

        public String getSuperEmail() { return superEmail; }
        public void setSuperEmail(String superEmail) { this.superEmail = superEmail; }
        public String getSuperPassword() { return superPassword; }
        public void setSuperPassword(String superPassword) { this.superPassword = superPassword; }
        public String getSchoolAdminEmail() { return schoolAdminEmail; }
        public void setSchoolAdminEmail(String schoolAdminEmail) { this.schoolAdminEmail = schoolAdminEmail; }
        public String getSchoolAdminPassword() { return schoolAdminPassword; }
        public void setSchoolAdminPassword(String schoolAdminPassword) { this.schoolAdminPassword = schoolAdminPassword; }

        public String getAdminEmail() { return adminEmail; }
        public void setAdminEmail(String adminEmail) { this.adminEmail = adminEmail; }
        public String getAdminPassword() { return adminPassword; }
        public void setAdminPassword(String adminPassword) { this.adminPassword = adminPassword; }
        public String getAlumnusEmail() { return alumnusEmail; }
        public void setAlumnusEmail(String alumnusEmail) { this.alumnusEmail = alumnusEmail; }
        public String getAlumnusPassword() { return alumnusPassword; }
        public void setAlumnusPassword(String alumnusPassword) { this.alumnusPassword = alumnusPassword; }
    }

    /** The SMS service that carries sign-in codes. Give one service its keys; with none, no SMS is sent. */
    public static class Sms {
        private String fast2smsKey;
        private String fast2smsOtpId;
        private String twilioSid;
        private String twilioToken;
        private String twilioFrom;

        public String getFast2smsKey() { return fast2smsKey; }
        public void setFast2smsKey(String fast2smsKey) { this.fast2smsKey = fast2smsKey; }
        public String getFast2smsOtpId() { return fast2smsOtpId; }
        public void setFast2smsOtpId(String fast2smsOtpId) { this.fast2smsOtpId = fast2smsOtpId; }
        public String getTwilioSid() { return twilioSid; }
        public void setTwilioSid(String twilioSid) { this.twilioSid = twilioSid; }
        public String getTwilioToken() { return twilioToken; }
        public void setTwilioToken(String twilioToken) { this.twilioToken = twilioToken; }
        public String getTwilioFrom() { return twilioFrom; }
        public void setTwilioFrom(String twilioFrom) { this.twilioFrom = twilioFrom; }
    }

    /** "Continue with Google": the OAuth client the institute made in Google Cloud. Empty means switched off. */
    public static class Google {
        private String clientId;
        private String clientSecret;

        public String getClientId() { return clientId; }
        public void setClientId(String clientId) { this.clientId = clientId; }
        public String getClientSecret() { return clientSecret; }
        public void setClientSecret(String clientSecret) { this.clientSecret = clientSecret; }
    }

    public static class Giving {
        /** Rupees per one unit of the foreign currency. */
        private Map<String, BigDecimal> indicativeRates = new LinkedHashMap<>();

        public Map<String, BigDecimal> getIndicativeRates() { return indicativeRates; }
        public void setIndicativeRates(Map<String, BigDecimal> indicativeRates) { this.indicativeRates = indicativeRates; }
    }
}
