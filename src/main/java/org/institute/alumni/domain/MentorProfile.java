package org.institute.alumni.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "mentor_profile")
public class MentorProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(optional = false)
    private Alumnus alumnus;

    @Column(length = 60)
    private String area;

    @Column(length = 400)
    private String topics;

    @Column(length = 120)
    private String availability;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Alumnus getAlumnus() { return alumnus; }
    public void setAlumnus(Alumnus alumnus) { this.alumnus = alumnus; }
    public String getArea() { return area; }
    public void setArea(String area) { this.area = area; }
    public String getTopics() { return topics; }
    public void setTopics(String topics) { this.topics = topics; }
    public String getAvailability() { return availability; }
    public void setAvailability(String availability) { this.availability = availability; }
}
