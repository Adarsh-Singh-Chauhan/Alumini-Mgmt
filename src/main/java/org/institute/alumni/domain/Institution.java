package org.institute.alumni.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;

/** A college or school on the platform. Its alumni and its admins belong to it. */
@Entity
@Table(name = "institution")
public class Institution {

    public enum Kind {
        COLLEGE("College"), UNIVERSITY("University"), SCHOOL("School");
        private final String label;
        Kind(String label) { this.label = label; }
        public String getLabel() { return label; }
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank @Size(max = 140) @Column(nullable = false, length = 140)
    private String name;

    @NotBlank @Size(max = 20) @Column(nullable = false, length = 20)
    private String shortName;

    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
    private Kind kind = Kind.COLLEGE;

    @Size(max = 80)
    private String city;

    @Size(max = 80)
    private String state;

    private boolean active = true;

    private LocalDateTime createdAt = LocalDateTime.now();

    public Long getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getShortName() { return shortName; }
    public void setShortName(String shortName) { this.shortName = shortName; }
    public Kind getKind() { return kind; }
    public void setKind(Kind kind) { this.kind = kind; }
    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }
    public String getState() { return state; }
    public void setState(String state) { this.state = state; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public String getPlace() {
        if (city == null || city.isBlank()) { return state == null ? "" : state; }
        return state == null || state.isBlank() ? city : city + ", " + state;
    }
}
