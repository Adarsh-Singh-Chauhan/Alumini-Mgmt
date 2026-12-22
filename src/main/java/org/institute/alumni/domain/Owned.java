package org.institute.alumni.domain;

/**
 * A record that belongs to one institution: its admins edit it, and no other institution's admins can.
 * A record with no institution is platform-wide and only the super admin edits it.
 */
public interface Owned {
    Institution getInstitution();
    void setInstitution(Institution institution);
}
