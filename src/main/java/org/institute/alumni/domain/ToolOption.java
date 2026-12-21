package org.institute.alumni.domain;

import jakarta.persistence.*;

/** One choice in a poll, or one candidate in an election. */
@Entity
@Table(name = "tool_option")
public class ToolOption {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    private ToolEntry entry;

    @Column(name = "option_label", nullable = false, length = 140)
    private String label;

    private int votes;

    public ToolOption() {}

    public ToolOption(ToolEntry entry, String label, int votes) {
        this.entry = entry;
        this.label = label;
        this.votes = votes;
    }

    public Long getId() { return id; }
    public ToolEntry getEntry() { return entry; }
    public String getLabel() { return label; }
    public int getVotes() { return votes; }
    public void setVotes(int votes) { this.votes = votes; }
}
