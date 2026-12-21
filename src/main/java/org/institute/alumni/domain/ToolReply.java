package org.institute.alumni.domain;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** An answer under a question, a message in a chat topic, or a lead on a missing batchmate. */
@Entity
@Table(name = "tool_reply")
public class ToolReply {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    private ToolEntry entry;

    @Column(length = 120)
    private String authorName;

    @Column(name = "reply_text", nullable = false, length = 1000)
    private String text;

    private LocalDateTime createdAt = LocalDateTime.now();

    public ToolReply() {}

    public ToolReply(ToolEntry entry, String authorName, String text) {
        this.entry = entry;
        this.authorName = authorName;
        this.text = text;
    }

    public String getPostedOn() {
        return DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH).format(createdAt);
    }

    public Long getId() { return id; }
    public ToolEntry getEntry() { return entry; }
    public String getAuthorName() { return authorName; }
    public String getText() { return text; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
