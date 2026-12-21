package org.institute.alumni.domain;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * One thing posted in one of the tools: a notice, a listing, a question, a poll, a ledger line.
 * The tool decides which of the optional columns it uses (see config.ToolShelf).
 */
@Entity
@Table(name = "tool_entry")
public class ToolEntry {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH);

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 40)
    private String tool;

    @Column(nullable = false, length = 140)
    private String title;

    @Column(length = 2000)
    private String body;

    @Column(length = 120)
    private String tag;

    @Column(length = 120)
    private String place;

    @Column(name = "web_link", length = 300)
    private String link;

    /** Ledger lines only. Money out is stored as a negative number. */
    private Long amountRupees;

    private LocalDate onDate;

    /** A key from the photo library, for entries shown with a picture. */
    @Column(length = 40)
    private String photo;

    @ManyToOne
    private Alumnus author;

    @Column(length = 120)
    private String authorName;

    private boolean approved;

    private LocalDateTime createdAt = LocalDateTime.now();

    @OneToMany(mappedBy = "entry", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<ToolReply> replies = new ArrayList<>();

    @OneToMany(mappedBy = "entry", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<ToolOption> options = new ArrayList<>();

    /** Tag, place and date on one line, leaving out whatever is empty. */
    public String getMeta() {
        List<String> parts = new ArrayList<>();
        if (tag != null && !tag.isBlank()) { parts.add(tag); }
        if (place != null && !place.isBlank()) { parts.add(place); }
        if (onDate != null) { parts.add(DAY.format(onDate)); }
        return String.join(" · ", parts);
    }

    public int getTotalVotes() {
        return options.stream().mapToInt(option -> option.getVotes()).sum();
    }

    public String getPostedOn() {
        return DAY.format(createdAt);
    }

    public Long getId() { return id; }
    public String getTool() { return tool; }
    public void setTool(String tool) { this.tool = tool; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getBody() { return body; }
    public void setBody(String body) { this.body = body; }
    public String getTag() { return tag; }
    public void setTag(String tag) { this.tag = tag; }
    public String getPlace() { return place; }
    public void setPlace(String place) { this.place = place; }
    public String getLink() { return link; }
    public void setLink(String link) { this.link = link; }
    public Long getAmountRupees() { return amountRupees; }
    public void setAmountRupees(Long amountRupees) { this.amountRupees = amountRupees; }
    public LocalDate getOnDate() { return onDate; }
    public void setOnDate(LocalDate onDate) { this.onDate = onDate; }
    public String getPhoto() { return photo; }
    public void setPhoto(String photo) { this.photo = photo; }
    public Alumnus getAuthor() { return author; }
    public void setAuthor(Alumnus author) { this.author = author; }
    public String getAuthorName() { return authorName; }
    public void setAuthorName(String authorName) { this.authorName = authorName; }
    public boolean isApproved() { return approved; }
    public void setApproved(boolean approved) { this.approved = approved; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public List<ToolReply> getReplies() { return replies; }
    public List<ToolOption> getOptions() { return options; }
}
