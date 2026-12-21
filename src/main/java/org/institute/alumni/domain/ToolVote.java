package org.institute.alumni.domain;

import jakarta.persistence.*;

/** Remembers that an account has voted, so each member votes once. It does not record the choice. */
@Entity
@Table(name = "tool_vote", uniqueConstraints = @UniqueConstraint(columnNames = {"entry_id", "voter"}))
public class ToolVote {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    private ToolEntry entry;

    @Column(nullable = false, length = 160)
    private String voter;

    public ToolVote() {}

    public ToolVote(ToolEntry entry, String voter) {
        this.entry = entry;
        this.voter = voter;
    }

    public Long getId() { return id; }
    public ToolEntry getEntry() { return entry; }
    public String getVoter() { return voter; }
}
