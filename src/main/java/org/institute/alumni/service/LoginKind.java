package org.institute.alumni.service;

import java.util.EnumSet;
import java.util.Set;
import org.institute.alumni.domain.Privilege;
import org.institute.alumni.domain.Role;

/**
 * The kinds of login the platform team hands out. Each is a role plus, for an institution's office, the
 * privileges that desk needs. The privileges can be changed afterwards, one by one.
 */
public enum LoginKind {

    SUPER("Platform team (super admin)", "Everything, on every institution. Give this only to your own team.",
            Role.SUPER_ADMIN, EnumSet.noneOf(Privilege.class)),
    HEAD("Institution admin: head of the alumni office", "Every privilege, for one college or school.",
            Role.ADMIN, EnumSet.allOf(Privilege.class)),
    STAFF("Office staff: members and posts", "Approves registrations and reads what members post.",
            Role.ADMIN, EnumSet.of(Privilege.MEMBERS, Privilege.POSTS)),
    EVENTS("Events desk: reunions and chapters", "Adds and edits reunions and city chapters.",
            Role.ADMIN, EnumSet.of(Privilege.EVENTS, Privilege.POSTS)),
    ACCOUNTS("Accounts desk: funds and reports", "Looks after funds and pledges, and reads the reports.",
            Role.ADMIN, EnumSet.of(Privilege.MONEY, Privilege.REPORTS)),
    EDITOR("Editor: magazine and home page", "Edits the magazine, people on the move and what members post.",
            Role.ADMIN, EnumSet.of(Privilege.CONTENT, Privilege.POSTS)),
    ALUMNUS("Alumnus (member)", "A member of one institution, approved straight away.",
            Role.ALUMNUS, EnumSet.noneOf(Privilege.class));

    private final String label;
    private final String detail;
    private final Role role;
    private final Set<Privilege> privileges;

    LoginKind(String label, String detail, Role role, Set<Privilege> privileges) {
        this.label = label;
        this.detail = detail;
        this.role = role;
        this.privileges = privileges;
    }

    public String getLabel() { return label; }
    public String getDetail() { return detail; }
    public Role getRole() { return role; }
    public Set<Privilege> getPrivileges() { return privileges; }
    public boolean isOffice() { return role == Role.ADMIN; }
    public boolean isMember() { return role == Role.ALUMNUS; }
    /** An office login and a member both belong to one institution; the platform team belongs to none. */
    public boolean isOfOneInstitution() { return role != Role.SUPER_ADMIN; }
}
