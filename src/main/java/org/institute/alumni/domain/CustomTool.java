package org.institute.alumni.domain;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * A tool the platform team made from the console, on top of the built-in ones: a list, a discussion or a poll
 * with its own name and labels. It can be for every institution or for one.
 */
@Entity
@Table(name = "custom_tool")
public class CustomTool {

    /** Who adds entries. */
    public enum Who {
        OFFICE("Only the alumni office adds"), MODERATED("Members add; the office reads each one first"), OPEN("Members add straight away");
        private final String label;
        Who(String label) { this.label = label; }
        public String getLabel() { return label; }
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** The word in the tool's address, such as "placements" in /tools/placements. */
    @Column(name = "tool_key", nullable = false, unique = true, length = 40)
    private String key;

    @Column(nullable = false, length = 40)
    private String name;

    @Column(nullable = false, length = 40)
    private String groupName;

    /** BOARD (a list), THREAD (a discussion with replies) or POLL. */
    @Column(nullable = false, length = 12)
    private String kind = "BOARD";

    @Column(length = 160)
    private String blurb;

    @Column(length = 12)
    private String tint = "indigo";

    @Column(length = 20)
    private String icon = "list";

    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 12)
    private Who who = Who.MODERATED;

    private boolean membersOnly;

    @Column(length = 40) private String titleLabel;
    @Column(length = 40) private String bodyLabel;
    @Column(length = 60) private String tagLabel;
    @Column(length = 40) private String placeLabel;
    @Column(length = 40) private String linkLabel;
    @Column(length = 30) private String noun;

    /** The one institution this tool is for; null when it is for all. */
    @ManyToOne
    private Institution onlyFor;

    private boolean active = true;

    private LocalDateTime createdAt = LocalDateTime.now();

    public Long getId() { return id; }
    public String getKey() { return key; }
    public void setKey(String key) { this.key = key; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getGroupName() { return groupName; }
    public void setGroupName(String groupName) { this.groupName = groupName; }
    public String getKind() { return kind; }
    public void setKind(String kind) { this.kind = kind; }
    public String getBlurb() { return blurb; }
    public void setBlurb(String blurb) { this.blurb = blurb; }
    public String getTint() { return tint; }
    public void setTint(String tint) { this.tint = tint; }
    public String getIcon() { return icon; }
    public void setIcon(String icon) { this.icon = icon; }
    public Who getWho() { return who; }
    public void setWho(Who who) { this.who = who; }
    public boolean isMembersOnly() { return membersOnly; }
    public void setMembersOnly(boolean membersOnly) { this.membersOnly = membersOnly; }
    public String getTitleLabel() { return titleLabel; }
    public void setTitleLabel(String titleLabel) { this.titleLabel = titleLabel; }
    public String getBodyLabel() { return bodyLabel; }
    public void setBodyLabel(String bodyLabel) { this.bodyLabel = bodyLabel; }
    public String getTagLabel() { return tagLabel; }
    public void setTagLabel(String tagLabel) { this.tagLabel = tagLabel; }
    public String getPlaceLabel() { return placeLabel; }
    public void setPlaceLabel(String placeLabel) { this.placeLabel = placeLabel; }
    public String getLinkLabel() { return linkLabel; }
    public void setLinkLabel(String linkLabel) { this.linkLabel = linkLabel; }
    public String getNoun() { return noun; }
    public void setNoun(String noun) { this.noun = noun; }
    public Institution getOnlyFor() { return onlyFor; }
    public void setOnlyFor(Institution onlyFor) { this.onlyFor = onlyFor; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
