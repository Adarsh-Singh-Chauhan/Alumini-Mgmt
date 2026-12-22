package org.institute.alumni.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "user_account")
public class UserAccount {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 160)
    private String email;

    /** A second way to sign in: the member's mobile number, stored as +919876543210. Empty when none was given. */
    @Column(unique = true, length = 20)
    private String mobile;

    @Column(nullable = false, length = 100)
    private String passwordHash;

    @Enumerated(EnumType.STRING) @Column(name = "account_role", nullable = false, length = 20)
    private Role role = Role.ALUMNUS;

    private boolean enabled;

    @OneToOne
    private Alumnus alumnus;

    /** The institution an admin or a member belongs to. Empty for the platform team. */
    @ManyToOne
    private Institution institution;

    /** What an institution admin may do, granted by the super admin. */
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "account_privilege", joinColumns = @JoinColumn(name = "account_id"))
    @Enumerated(EnumType.STRING) @Column(name = "privilege", length = 20)
    private java.util.Set<Privilege> privileges = java.util.EnumSet.noneOf(Privilege.class);

    /** A name for an admin account, such as "YIT alumni office". */
    @Column(length = 120)
    private String displayName;

    private java.time.LocalDateTime createdAt = java.time.LocalDateTime.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getMobile() { return mobile; }
    public void setMobile(String mobile) { this.mobile = mobile; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }
    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public Alumnus getAlumnus() { return alumnus; }
    public void setAlumnus(Alumnus alumnus) { this.alumnus = alumnus; }
    public Institution getInstitution() { return institution; }
    public void setInstitution(Institution institution) { this.institution = institution; }
    public java.util.Set<Privilege> getPrivileges() { return privileges; }
    public void setPrivileges(java.util.Set<Privilege> privileges) { this.privileges = privileges; }
    public String getDisplayName() { return displayName; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }
    public java.time.LocalDateTime getCreatedAt() { return createdAt; }
    public boolean has(Privilege p) { return role == Role.SUPER_ADMIN || (role == Role.ADMIN && privileges.contains(p)); }
}
