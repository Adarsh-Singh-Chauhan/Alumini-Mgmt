package org.institute.alumni.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;

@Entity
@Table(name = "site_figure")
public class SiteFigure {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "fig_key", nullable = false, unique = true, length = 40)
    private String figKey;

    @Min(0) @Column(name = "fig_value", nullable = false)
    private long amount;

    @NotBlank @Size(max = 120)
    private String label;

    private int sortOrder;

    public Long getId() { return id; }
    public String getFigKey() { return figKey; }
    public void setFigKey(String figKey) { this.figKey = figKey; }
    public long getAmount() { return amount; }
    public void setAmount(long amount) { this.amount = amount; }
    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label; }
    public int getSortOrder() { return sortOrder; }
    public void setSortOrder(int sortOrder) { this.sortOrder = sortOrder; }
}
