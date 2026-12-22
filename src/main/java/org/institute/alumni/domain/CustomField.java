package org.institute.alumni.domain;

import jakarta.persistence.*;
import java.util.List;

/**
 * A question one institution asks its own alumni on top of the standard ones: a hostel, a house, a passing-out
 * section. The platform team adds these for a college or school; its alumni answer when they register and on
 * their Account page.
 */
@Entity
@Table(name = "custom_field")
public class CustomField {

    public enum Type {
        TEXT("Short text"), LONG_TEXT("Long text"), NUMBER("Number"), DATE("Date"), CHOICE("One from a list"), YES_NO("Yes or no");
        private final String label;
        Type(String label) { this.label = label; }
        public String getLabel() { return label; }
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    private Institution institution;

    @Column(nullable = false, length = 80)
    private String label;

    @Enumerated(EnumType.STRING) @Column(name = "field_type", nullable = false, length = 20)
    private Type type = Type.TEXT;

    private boolean required;

    /** For a list: the choices, one on each line. */
    @Column(name = "choices", length = 600)
    private String choices;

    @Column(name = "hint", length = 160)
    private String hint;

    @Column(name = "sort_order")
    private int order;

    private boolean active = true;

    /** Asked on the registration form too; otherwise only on the Account page. */
    private boolean atRegistration = true;

    /** Shown on the member's profile to signed-in alumni; otherwise only the member and the office see it. */
    private boolean onProfile;

    public Long getId() { return id; }
    public Institution getInstitution() { return institution; }
    public void setInstitution(Institution institution) { this.institution = institution; }
    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label; }
    public Type getType() { return type; }
    public void setType(Type type) { this.type = type; }
    public boolean isRequired() { return required; }
    public void setRequired(boolean required) { this.required = required; }
    public String getChoices() { return choices; }
    public void setChoices(String choices) { this.choices = choices; }
    public String getHint() { return hint; }
    public void setHint(String hint) { this.hint = hint; }
    public int getOrder() { return order; }
    public void setOrder(int order) { this.order = order; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public boolean isAtRegistration() { return atRegistration; }
    public void setAtRegistration(boolean atRegistration) { this.atRegistration = atRegistration; }
    public boolean isOnProfile() { return onProfile; }
    public void setOnProfile(boolean onProfile) { this.onProfile = onProfile; }

    /** The choices of a list, in the order they were typed. */
    public List<String> getChoiceList() {
        if (choices == null || choices.isBlank()) {
            return List.of();
        }
        return choices.lines().map(String::trim).filter(line -> !line.isEmpty()).distinct().toList();
    }

    /** The name of this field's input in a form. */
    public String getInputName() { return "extra_" + id; }
}
