package org.institute.alumni.service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.institute.alumni.config.HelpDesk;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * The helper's answers from Google Gemini. Called only from the server, so the key never reaches a browser.
 * The model is told what this site is and which pages exist; a link it gives is kept only when it names
 * one of those pages. When there is no key, or the call fails, the caller falls back to the fixed list.
 */
@Service
public class AiHelper {

    private static final Logger LOG = LoggerFactory.getLogger(AiHelper.class);
    private static final Pattern LINK = Pattern.compile("(?im)^\\s*LINK:\\s*(/[a-z0-9/_-]*)\\s*$");

    /** Pages the helper may send people to, with what each is for. */
    static final Map<String, String> PAGES = new LinkedHashMap<>();
    static {
        PAGES.put("/register", "register as alumni of your college or school");
        PAGES.put("/login", "sign in");
        PAGES.put("/directory", "search alumni by name, batch, programme, city or employer");
        PAGES.put("/jobs", "jobs and internships posted by alumni, mostly computer science and software");
        PAGES.put("/mentors", "find an alumni mentor");
        PAGES.put("/reunions", "reunions and events, and RSVP");
        PAGES.put("/chapters", "city chapters in India and abroad");
        PAGES.put("/giving", "give to funds such as the startup seed fund and scholarships (demo: pledge only, no payment)");
        PAGES.put("/class-notes", "class notes: news from batchmates");
        PAGES.put("/magazine", "the alumni magazine");
        PAGES.put("/tools", "35 tools: polls, elections, card, payments ledger, forums, events and more");
        PAGES.put("/account", "your own profile and privacy settings");
        PAGES.put("/guide", "the user guide");
        PAGES.put("/phone", "the phone app preview");
        PAGES.put("/platform", "how the platform works for colleges and schools");
    }

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private final ObjectMapper json;
    private final HelpDesk desk;
    private final String key;
    private final String model;

    public AiHelper(ObjectMapper json, HelpDesk desk, @Value("${app.ai.key:}") String key,
            @Value("${app.ai.model:gemini-3.5-flash-lite}") String model) {
        this.json = json;
        this.desk = desk;
        this.key = key == null ? "" : key.trim();
        this.model = model.matches("[a-z0-9.-]+") ? model : "gemini-3.5-flash-lite";
    }

    public boolean isOn() {
        return !key.isEmpty();
    }

    public String getModel() {
        return model;
    }

    /** One turn of the conversation: who said it and what. */
    public record Turn(String role, String text) { }

    /** The reply text, and a page link if the model gave a known one. */
    public record Reply(String text, String href) { }

    public Optional<Reply> ask(List<Turn> history, String question, String who) {
        if (!isOn()) {
            return Optional.empty();
        }
        try {
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("system_instruction", Map.of("parts", List.of(Map.of("text", brief(who)))));
            List<Map<String, Object>> contents = new ArrayList<>();
            for (Turn t : history) {
                contents.add(Map.of("role", t.role(), "parts", List.of(Map.of("text", t.text()))));
            }
            contents.add(Map.of("role", "user", "parts", List.of(Map.of("text", question))));
            body.put("contents", contents);
            body.put("generationConfig", Map.of("maxOutputTokens", 700, "temperature", 0.4));
            HttpRequest req = HttpRequest.newBuilder(URI.create("https://generativelanguage.googleapis.com/v1beta/models/" + model + ":generateContent"))
                    .timeout(Duration.ofSeconds(20))
                    .header("Content-Type", "application/json")
                    .header("x-goog-api-key", key)
                    .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body), StandardCharsets.UTF_8))
                    .build();
            HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (res.statusCode() != 200) {
                LOG.warn("Helper AI answered {}", res.statusCode());
                return Optional.empty();
            }
            JsonNode parts = json.readTree(res.body()).path("candidates").path(0).path("content").path("parts");
            StringBuilder text = new StringBuilder();
            for (JsonNode p : parts) {
                if (!p.path("thought").asBoolean(false)) {
                    text.append(p.path("text").asString(""));
                }
            }
            return Optional.ofNullable(tidy(text.toString()));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return Optional.empty();
        } catch (Exception e) {
            LOG.warn("Helper AI call failed: {}", e.getClass().getSimpleName());
            return Optional.empty();
        }
    }

    /** Takes the LINK line out of the text, keeps it only for a known page, and strips markdown marks. */
    public static Reply tidy(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String href = null;
        Matcher m = LINK.matcher(raw);
        if (m.find()) {
            String path = m.group(1).replaceAll("/+$", "");
            if (PAGES.containsKey(path.isEmpty() ? "/" : path)) {
                href = path;
            }
        }
        String text = LINK.matcher(raw).replaceAll("")
                .replaceAll("\\*\\*|__|`|^#+\\s*", "")
                .replaceAll("(?m)^\\s*[*-]\\s+", "• ")
                .trim();
        if (text.length() > 900) {
            text = text.substring(0, 900).trim() + "…";
        }
        return text.isEmpty() ? null : new Reply(text, href);
    }

    private String brief(String who) {
        StringBuilder b = new StringBuilder();
        b.append("You are the helper on an alumni web app for Indian colleges and schools, built by Team Bytes. ");
        b.append("Each college or school has its own alumni office (admin), and a platform team (super admin) above them. ");
        b.append("Alumni register with their institution; its office approves them; then they can sign in. ");
        b.append("The person asking is: ").append(who).append(".\n\n");
        b.append("Rules:\n");
        b.append("- Reply in the language the person used: English, Hindi or Hinglish (Hindi in Latin letters).\n");
        b.append("- Plain text only, no markdown. At most 90 words. Start with the answer itself: no greeting and no filler opening. Be warm, direct and respectful.\n");
        b.append("- Explain how to do things on THIS site. For general career or study questions give a short useful answer and point to a page here.\n");
        b.append("- Never ask for, or accept, a password, OTP, Aadhaar or bank details. Payments are not taken here: pledges are only recorded.\n");
        b.append("- Do not invent names of real people, real phone numbers or emails.\n");
        b.append("- If one page fits, end with a final line exactly like: LINK: /jobs (only these paths):\n");
        PAGES.forEach((path, what) -> b.append("  ").append(path).append(" = ").append(what).append('\n'));
        b.append("\nFacts about the site:\n");
        for (HelpDesk.Topic t : desk.getTopics()) {
            b.append("- ").append(t.question()).append(' ').append(t.answer()).append('\n');
        }
        return b.toString();
    }

    /** For tests: the pages a link may point to. */
    static Set<String> pages() {
        return PAGES.keySet();
    }
}
