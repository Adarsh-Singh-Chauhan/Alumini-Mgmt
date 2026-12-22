package org.institute.alumni.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;

@Entity
@Table(name = "fund")
public class Fund implements Owned {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String slug;

    @NotBlank @Size(max = 120)
    private String name;

    @Size(max = 80)
    private String label;

    @Size(max = 400) @Column(length = 400)
    private String statement;

    @Size(max = 2000) @Column(length = 2000)
    private String description;

    @Min(1)
    private long goalRupees;

    @Min(0)
    private long raisedRupees;

    @Min(0)
    private int donors;

    private boolean featured;

    @Size(max = 160)
    private String progressLine;

    public Long getId() { return id; }
    public String getSlug() { return slug; }
    public void setSlug(String slug) { this.slug = slug; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label; }
    public String getStatement() { return statement; }
    public void setStatement(String statement) { this.statement = statement; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public long getGoalRupees() { return goalRupees; }
    public void setGoalRupees(long goalRupees) { this.goalRupees = goalRupees; }
    public long getRaisedRupees() { return raisedRupees; }
    public void setRaisedRupees(long raisedRupees) { this.raisedRupees = raisedRupees; }
    public int getDonors() { return donors; }
    public void setDonors(int donors) { this.donors = donors; }
    public boolean isFeatured() { return featured; }
    public void setFeatured(boolean featured) { this.featured = featured; }
    public String getProgressLine() { return progressLine; }
    public void setProgressLine(String progressLine) { this.progressLine = progressLine; }

    /** The institution this record belongs to; none means platform-wide. */
    @ManyToOne(fetch = FetchType.LAZY)
    private Institution institution;

    @Override public Institution getInstitution() { return institution; }
    @Override public void setInstitution(Institution institution) { this.institution = institution; }
}
