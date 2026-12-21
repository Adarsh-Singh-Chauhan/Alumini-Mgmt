package org.institute.alumni.domain;

import jakarta.persistence.*;
import java.time.*;

@Entity
@Table(name = "class_note")
public class ClassNote {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    private Batch batch;

    @ManyToOne
    private Alumnus author;

    @Column(name = "note_text", nullable = false, length = 800)
    private String text;

    private boolean approved;

    private boolean featured;

    private LocalDateTime createdAt = LocalDateTime.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Batch getBatch() { return batch; }
    public void setBatch(Batch batch) { this.batch = batch; }
    public Alumnus getAuthor() { return author; }
    public void setAuthor(Alumnus author) { this.author = author; }
    public String getText() { return text; }
    public void setText(String text) { this.text = text; }
    public boolean isApproved() { return approved; }
    public void setApproved(boolean approved) { this.approved = approved; }
    public boolean isFeatured() { return featured; }
    public void setFeatured(boolean featured) { this.featured = featured; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
