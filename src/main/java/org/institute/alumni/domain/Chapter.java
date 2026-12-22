package org.institute.alumni.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;

@Entity
@Table(name = "chapter")
public class Chapter implements Owned {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 80)
    private String slug;

    @NotBlank @Size(max = 80)
    private String name;

    @NotBlank @Size(max = 80)
    private String city;

    @NotBlank @Size(max = 80)
    private String country;

    private boolean abroad;

    @NotBlank @Column(nullable = false, length = 60)
    private String timeZone = "Asia/Kolkata";

    @Min(0)
    private int members;

    @ManyToOne
    private Alumnus convenor;

    @Size(max = 1200) @Column(length = 1200)
    private String about;

    public Long getId() { return id; }
    public String getSlug() { return slug; }
    public void setSlug(String slug) { this.slug = slug; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }
    public String getCountry() { return country; }
    public void setCountry(String country) { this.country = country; }
    public boolean isAbroad() { return abroad; }
    public void setAbroad(boolean abroad) { this.abroad = abroad; }
    public String getTimeZone() { return timeZone; }
    public void setTimeZone(String timeZone) { this.timeZone = timeZone; }
    public int getMembers() { return members; }
    public void setMembers(int members) { this.members = members; }
    public Alumnus getConvenor() { return convenor; }
    public void setConvenor(Alumnus convenor) { this.convenor = convenor; }
    public String getAbout() { return about; }
    public void setAbout(String about) { this.about = about; }

    /** The institution this record belongs to; none means platform-wide. */
    @ManyToOne(fetch = FetchType.LAZY)
    private Institution institution;

    @Override public Institution getInstitution() { return institution; }
    @Override public void setInstitution(Institution institution) { this.institution = institution; }
}
