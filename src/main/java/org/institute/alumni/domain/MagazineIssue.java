package org.institute.alumni.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.time.*;
import org.springframework.format.annotation.DateTimeFormat;

@Entity
@Table(name = "magazine_issue")
public class MagazineIssue implements Owned {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String slug;

    @NotBlank @Size(max = 120)
    private String title;

    @Size(max = 60)
    private String season;

    @NotNull @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate publishedOn;

    @Size(max = 40)
    private String photo = "kahn_plaza";

    @Size(max = 2000) @Column(length = 2000)
    private String contents;

    @Size(max = 1000) @Column(length = 1000)
    private String editorNote;

    public Long getId() { return id; }
    public String getSlug() { return slug; }
    public void setSlug(String slug) { this.slug = slug; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getSeason() { return season; }
    public void setSeason(String season) { this.season = season; }
    public LocalDate getPublishedOn() { return publishedOn; }
    public void setPublishedOn(LocalDate publishedOn) { this.publishedOn = publishedOn; }
    public String getPhoto() { return photo; }
    public void setPhoto(String photo) { this.photo = photo; }
    public String getContents() { return contents; }
    public void setContents(String contents) { this.contents = contents; }
    public String getEditorNote() { return editorNote; }
    public void setEditorNote(String editorNote) { this.editorNote = editorNote; }

    /** The institution this record belongs to; none means platform-wide. */
    @ManyToOne(fetch = FetchType.LAZY)
    private Institution institution;

    @Override public Institution getInstitution() { return institution; }
    @Override public void setInstitution(Institution institution) { this.institution = institution; }
}
