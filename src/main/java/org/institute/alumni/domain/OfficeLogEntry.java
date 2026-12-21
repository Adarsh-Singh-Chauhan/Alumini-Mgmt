package org.institute.alumni.domain;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** One line in the activity log: who in the office did what, and when. */
@Entity
@Table(name = "office_log")
public class OfficeLogEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "logged_at", nullable = false)
    private LocalDateTime at = LocalDateTime.now();

    @Column(nullable = false, length = 160)
    private String actor;

    @Column(name = "log_action", nullable = false, length = 60)
    private String action;

    @Column(length = 400)
    private String detail;

    public OfficeLogEntry() {}

    public OfficeLogEntry(String actor, String action, String detail) {
        this.actor = actor;
        this.action = action;
        this.detail = detail;
    }

    public String getWhen() {
        return DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", Locale.ENGLISH).format(at);
    }

    public Long getId() { return id; }
    public LocalDateTime getAt() { return at; }
    public String getActor() { return actor; }
    public String getAction() { return action; }
    public String getDetail() { return detail; }
}
