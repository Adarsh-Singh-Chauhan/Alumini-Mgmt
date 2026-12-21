package org.institute.alumni.domain;

import jakarta.persistence.*;
import java.time.*;

@Entity
@Table(name = "job")
public class Job {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 140)
    private String title;

    private String company;

    private String city;

    private String country;

    @Column(name = "job_type", length = 40)
    private String jobType;

    @Column(length = 60)
    private String area;

    @ManyToOne
    private Alumnus postedBy;

    @Column(length = 1200)
    private String description;

    private LocalDate postedOn = LocalDate.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getCompany() { return company; }
    public void setCompany(String company) { this.company = company; }
    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }
    public String getCountry() { return country; }
    public void setCountry(String country) { this.country = country; }
    public String getJobType() { return jobType; }
    public void setJobType(String jobType) { this.jobType = jobType; }
    public String getArea() { return area; }
    public void setArea(String area) { this.area = area; }
    public Alumnus getPostedBy() { return postedBy; }
    public void setPostedBy(Alumnus postedBy) { this.postedBy = postedBy; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public LocalDate getPostedOn() { return postedOn; }
    public void setPostedOn(LocalDate postedOn) { this.postedOn = postedOn; }
}
