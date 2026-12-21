package org.institute.alumni.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.time.*;

@Entity
@Table(name = "chapter_meet")
public class ChapterMeet {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    private Chapter chapter;

    @Column(nullable = false)
    private LocalDateTime startsAt;

    @Size(max = 120)
    private String venue;

    @Column(length = 600)
    private String details;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Chapter getChapter() { return chapter; }
    public void setChapter(Chapter chapter) { this.chapter = chapter; }
    public LocalDateTime getStartsAt() { return startsAt; }
    public void setStartsAt(LocalDateTime startsAt) { this.startsAt = startsAt; }
    public String getVenue() { return venue; }
    public void setVenue(String venue) { this.venue = venue; }
    public String getDetails() { return details; }
    public void setDetails(String details) { this.details = details; }
}
