package org.institute.alumni.domain;

import jakarta.persistence.*;

/** One member's answer to one of their institution's own questions. */
@Entity
@Table(name = "custom_answer", uniqueConstraints = @UniqueConstraint(columnNames = {"alumnus_id", "field_id"}))
public class CustomAnswer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private Alumnus alumnus;

    @ManyToOne(optional = false)
    private CustomField field;

    @Column(name = "answer", nullable = false, length = 600)
    private String text;

    public Long getId() { return id; }
    public Alumnus getAlumnus() { return alumnus; }
    public void setAlumnus(Alumnus alumnus) { this.alumnus = alumnus; }
    public CustomField getField() { return field; }
    public void setField(CustomField field) { this.field = field; }
    public String getText() { return text; }
    public void setText(String text) { this.text = text; }
}
