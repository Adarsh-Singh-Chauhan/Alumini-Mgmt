package org.institute.alumni.domain;

import jakarta.persistence.*;
import java.time.*;

@Entity
@Table(name = "pledge")
public class Pledge {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    private Fund fund;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false, length = 160)
    private String email;

    private long amountRupees;

    @ManyToOne
    private Alumnus alumnus;

    @Column(length = 400)
    private String note;

    @Column(length = 80)
    private String gatewayReference;

    private LocalDateTime createdAt = LocalDateTime.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Fund getFund() { return fund; }
    public void setFund(Fund fund) { this.fund = fund; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public long getAmountRupees() { return amountRupees; }
    public void setAmountRupees(long amountRupees) { this.amountRupees = amountRupees; }
    public Alumnus getAlumnus() { return alumnus; }
    public void setAlumnus(Alumnus alumnus) { this.alumnus = alumnus; }
    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
    public String getGatewayReference() { return gatewayReference; }
    public void setGatewayReference(String gatewayReference) { this.gatewayReference = gatewayReference; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
