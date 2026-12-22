package org.institute.alumni.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.time.*;
import org.springframework.format.annotation.DateTimeFormat;

@Entity
@Table(name = "person_on_the_move")
public class PersonOnTheMove implements Owned {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank @Size(max = 120)
    private String name;

    @Size(max = 20)
    private String programmeCode;

    private Integer batchYear;

    @NotBlank @Size(max = 400) @Column(length = 400)
    private String news;

    @ManyToOne
    private Alumnus alumnus;

    @ManyToOne
    private MagazineIssue issue;

    private boolean published = true;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate postedOn = LocalDate.now();

    public Long getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getProgrammeCode() { return programmeCode; }
    public void setProgrammeCode(String programmeCode) { this.programmeCode = programmeCode; }
    public Integer getBatchYear() { return batchYear; }
    public void setBatchYear(Integer batchYear) { this.batchYear = batchYear; }
    public String getNews() { return news; }
    public void setNews(String news) { this.news = news; }
    public Alumnus getAlumnus() { return alumnus; }
    public void setAlumnus(Alumnus alumnus) { this.alumnus = alumnus; }
    public MagazineIssue getIssue() { return issue; }
    public void setIssue(MagazineIssue issue) { this.issue = issue; }
    public boolean isPublished() { return published; }
    public void setPublished(boolean published) { this.published = published; }
    public LocalDate getPostedOn() { return postedOn; }
    public void setPostedOn(LocalDate postedOn) { this.postedOn = postedOn; }

    /** The institution this record belongs to; none means platform-wide. */
    @ManyToOne(fetch = FetchType.LAZY)
    private Institution institution;

    @Override public Institution getInstitution() { return institution; }
    @Override public void setInstitution(Institution institution) { this.institution = institution; }
}
