package org.institute.alumni.config;

import java.util.List;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/** Read by the templates as {@code @site}: institute identity and who is signed in. */
@Component("site")
public class Site {

    /** A navigation link. */
    public record Link(String href, String label) {
        public String getHref() { return href; }
        public String getLabel() { return label; }
    }

    private static final List<Link> NAV = List.of(
            new Link("/class-notes", "Batch news"), new Link("/directory", "Directory"), new Link("/chapters", "Chapters"),
            new Link("/reunions", "Reunions"), new Link("/magazine", "Magazine"), new Link("/giving", "Giving"),
            new Link("/tools", "Tools"));

    private static final List<Link> MORE = List.of(
            new Link("/tools", "All tools"), new Link("/jobs", "Jobs"), new Link("/mentors", "Mentors"),
            new Link("/phone", "Phone app"), new Link("/platform", "About the platform"), new Link("/guide", "Guide"));

    private final AppProperties props;

    @org.springframework.beans.factory.annotation.Value("${app.hero-video:}")
    private String heroVideo;
    @org.springframework.beans.factory.annotation.Value("${app.hero-poster:}")
    private String heroPoster;

    /** The campus film the home page plays first; empty for photos only. */
    public String getHeroVideo() { return heroVideo == null ? "" : heroVideo; }
    public String getHeroPoster() { return heroPoster == null ? "" : heroPoster; }

    public Site(AppProperties props) {
        this.props = props;
    }

    /** The links in the header. */
    public List<Link> getNav() { return NAV; }

    /** Pages that live in the footer and the small-screen menu. */
    public List<Link> getMore() { return MORE; }

    public String getName() { return props.getInstitute().getName(); }
    public String getOffice() { return props.getInstitute().getOffice(); }
    public String getShortName() { return props.getInstitute().getShortName(); }
    public String getCrestText() { return props.getInstitute().getCrestText(); }

    /** Only a plain hex colour is passed through to the page's style attribute. */
    public String getAccent() {
        String accent = props.getInstitute().getAccent();
        return accent != null && accent.matches("#[0-9A-Fa-f]{3,8}") ? accent : "#C8102E";
    }

    /** Portfolio sites for the phone preview. Only plain https addresses are passed to the page. */
    public List<AppProperties.Portfolio> getPortfolios() {
        return props.getPortfolios().stream()
                .filter(one -> one.getUrl() != null && one.getUrl().matches("https://[A-Za-z0-9.-]+(/[A-Za-z0-9._~/-]*)?")
                        && one.getName() != null && !one.getName().isBlank())
                .toList();
    }

    public AccountPrincipal getMe() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getPrincipal() instanceof AccountPrincipal p ? p : null;
    }

    public boolean isSignedIn() { return getMe() != null; }
    public boolean isAdmin() { return getMe() != null && getMe().isAdmin(); }
    public boolean isSuper() { return getMe() != null && getMe().isSuper(); }
}
