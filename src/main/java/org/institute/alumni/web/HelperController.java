package org.institute.alumni.web;

import jakarta.servlet.http.HttpSession;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.institute.alumni.config.Site;
import org.institute.alumni.service.AiHelper;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * The helper's question box. A question goes to the AI on the server; the browser only sees the answer.
 * Each visitor's session keeps the last few turns, and a limit per hour keeps the cost in check.
 * When the AI is off or fails, the answer says so and the page falls back to its own list.
 */
@RestController
public class HelperController {

    private static final int KEEP_TURNS = 6;
    private static final long HOUR = 3_600_000L;

    private final AiHelper ai;
    private final Site site;
    private final int perHour;

    public HelperController(AiHelper ai, Site site, @org.springframework.beans.factory.annotation.Value("${app.ai.questions-per-hour:30}") int perHour) {
        this.ai = ai;
        this.site = site;
        this.perHour = perHour;
    }

    public record Question(String q) { }

    @PostMapping(path = "/helper/ask", produces = "application/json")
    @SuppressWarnings("unchecked")
    public ResponseEntity<Map<String, Object>> ask(@RequestBody Question body, HttpSession session) {
        Map<String, Object> out = new LinkedHashMap<>();
        String q = body == null || body.q() == null ? "" : body.q().strip();
        if (q.isEmpty()) {
            out.put("ok", false);
            return ResponseEntity.badRequest().body(out);
        }
        if (q.length() > 300) {
            q = q.substring(0, 300);
        }
        if (!ai.isOn()) {
            out.put("ok", false);
            out.put("reason", "off");
            return ResponseEntity.ok(out);
        }
        Deque<Long> times = (Deque<Long>) session.getAttribute("helper.times");
        if (times == null) {
            times = new ArrayDeque<>();
        }
        long now = System.currentTimeMillis();
        while (!times.isEmpty() && now - times.peekFirst() > HOUR) {
            times.pollFirst();
        }
        if (times.size() >= perHour) {
            out.put("ok", false);
            out.put("reason", "limit");
            out.put("text", "You have asked a lot this hour. The buttons below still work, and the AI is back in a while.");
            return ResponseEntity.ok(out);
        }
        times.addLast(now);
        session.setAttribute("helper.times", times);

        List<AiHelper.Turn> history = (List<AiHelper.Turn>) session.getAttribute("helper.history");
        if (history == null) {
            history = new ArrayList<>();
        }
        String who = site.isSuper() ? "the platform team's super admin" : site.isAdmin() ? "an institution's alumni office admin"
                : site.isSignedIn() ? "a signed-in alumnus" : "a visitor who has not signed in";
        var reply = ai.ask(history, q, who);
        if (reply.isEmpty()) {
            out.put("ok", false);
            out.put("reason", "failed");
            return ResponseEntity.ok(out);
        }
        history.add(new AiHelper.Turn("user", q));
        history.add(new AiHelper.Turn("model", reply.get().text()));
        while (history.size() > KEEP_TURNS * 2) {
            history.remove(0);
        }
        session.setAttribute("helper.history", history);
        out.put("ok", true);
        out.put("text", reply.get().text());
        if (reply.get().href() != null) {
            out.put("href", reply.get().href());
        }
        return ResponseEntity.ok(out);
    }
}
