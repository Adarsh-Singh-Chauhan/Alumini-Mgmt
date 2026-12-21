package org.institute.alumni.domain;

import jakarta.persistence.*;
import java.time.*;

@Entity
@Table(name = "rsvp")
public class Rsvp {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    private Reunion reunion;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false, length = 160)
    private String email;

    @ManyToOne
    private Alumnus alumnus;

    private boolean attending;

    private int guests;

    private boolean needsHostelRoom;

    private LocalDateTime createdAt = LocalDateTime.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Reunion getReunion() { return reunion; }
    public void setReunion(Reunion reunion) { this.reunion = reunion; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public Alumnus getAlumnus() { return alumnus; }
    public void setAlumnus(Alumnus alumnus) { this.alumnus = alumnus; }
    public boolean isAttending() { return attending; }
    public void setAttending(boolean attending) { this.attending = attending; }
    public int getGuests() { return guests; }
    public void setGuests(int guests) { this.guests = guests; }
    public boolean isNeedsHostelRoom() { return needsHostelRoom; }
    public void setNeedsHostelRoom(boolean needsHostelRoom) { this.needsHostelRoom = needsHostelRoom; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
