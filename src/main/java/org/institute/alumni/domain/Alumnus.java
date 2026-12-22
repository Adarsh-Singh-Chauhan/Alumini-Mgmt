package org.institute.alumni.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.time.*;
import java.util.*;

@Entity
@Table(name = "alumnus")
public class Alumnus {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank @Size(max = 120) @Column(nullable = false, length = 120)
    private String fullName;

    @ManyToOne(optional = false)
    private Programme programme;

    @ManyToOne(optional = false)
    private Batch batch;

    @Size(max = 40)
    private String rollNumber;

    @Size(max = 80)
    private String hostel;

    @Size(max = 120)
    private String roleTitle;

    @Size(max = 120)
    private String company;

    @Size(max = 80)
    private String city;

    @Size(max = 80)
    private String country;

    @Size(max = 160)
    private String email;

    @Size(max = 40)
    private String phone;

    private boolean showEmail;

    private boolean showPhone;

    private boolean approved;

    @Size(max = 1200) @Column(length = 1200)
    private String bio;

    @ManyToMany @JoinTable(name = "alumnus_chapter", joinColumns = @JoinColumn(name = "alumnus_id"), inverseJoinColumns = @JoinColumn(name = "chapter_id"))
    private Set<Chapter> chapters = new LinkedHashSet<>();

    private LocalDateTime createdAt = LocalDateTime.now();

    /** The college or school this member studied at. */
    @ManyToOne
    private Institution institution;

    public Institution getInstitution() { return institution; }
    public void setInstitution(Institution institution) { this.institution = institution; }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public Programme getProgramme() { return programme; }
    public void setProgramme(Programme programme) { this.programme = programme; }
    public Batch getBatch() { return batch; }
    public void setBatch(Batch batch) { this.batch = batch; }
    public String getRollNumber() { return rollNumber; }
    public void setRollNumber(String rollNumber) { this.rollNumber = rollNumber; }
    public String getHostel() { return hostel; }
    public void setHostel(String hostel) { this.hostel = hostel; }
    public String getRoleTitle() { return roleTitle; }
    public void setRoleTitle(String roleTitle) { this.roleTitle = roleTitle; }
    public String getCompany() { return company; }
    public void setCompany(String company) { this.company = company; }
    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }
    public String getCountry() { return country; }
    public void setCountry(String country) { this.country = country; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public boolean isShowEmail() { return showEmail; }
    public void setShowEmail(boolean showEmail) { this.showEmail = showEmail; }
    public boolean isShowPhone() { return showPhone; }
    public void setShowPhone(boolean showPhone) { this.showPhone = showPhone; }
    public boolean isApproved() { return approved; }
    public void setApproved(boolean approved) { this.approved = approved; }
    public String getBio() { return bio; }
    public void setBio(String bio) { this.bio = bio; }
    public Set<Chapter> getChapters() { return chapters; }
    public void setChapters(Set<Chapter> chapters) { this.chapters = chapters; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
