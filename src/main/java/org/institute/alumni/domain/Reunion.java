package org.institute.alumni.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.time.*;
import org.springframework.format.annotation.DateTimeFormat;

@Entity
@Table(name = "reunion")
public class Reunion implements Owned {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String slug;

    @NotBlank @Size(max = 120)
    private String title;

    @Size(max = 40)
    private String yearsLabel;

    private Integer batchYear;

    @NotNull @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate startDate;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate endDate;

    @NotBlank @Size(max = 60)
    private String dateLabel;

    @NotBlank @Size(max = 80)
    private String place;

    @Size(max = 40)
    private String photo = "kahn_lawn";

    @Size(max = 2000) @Column(length = 2000)
    private String description;

    @Size(max = 2000) @Column(length = 2000)
    private String schedule;

    public Long getId() { return id; }
    public String getSlug() { return slug; }
    public void setSlug(String slug) { this.slug = slug; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getYearsLabel() { return yearsLabel; }
    public void setYearsLabel(String yearsLabel) { this.yearsLabel = yearsLabel; }
    public Integer getBatchYear() { return batchYear; }
    public void setBatchYear(Integer batchYear) { this.batchYear = batchYear; }
    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
    public LocalDate getEndDate() { return endDate; }
    public void setEndDate(LocalDate endDate) { this.endDate = endDate; }
    public String getDateLabel() { return dateLabel; }
    public void setDateLabel(String dateLabel) { this.dateLabel = dateLabel; }
    public String getPlace() { return place; }
    public void setPlace(String place) { this.place = place; }
    public String getPhoto() { return photo; }
    public void setPhoto(String photo) { this.photo = photo; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getSchedule() { return schedule; }
    public void setSchedule(String schedule) { this.schedule = schedule; }

    /** The institution this record belongs to; none means platform-wide. */
    @ManyToOne(fetch = FetchType.LAZY)
    private Institution institution;

    @Override public Institution getInstitution() { return institution; }
    @Override public void setInstitution(Institution institution) { this.institution = institution; }
}
