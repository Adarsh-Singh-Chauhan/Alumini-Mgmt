package org.institute.alumni.domain;

/**
 * Who someone is on the platform. The hierarchy runs top down:
 * SUPER_ADMIN (the platform team) creates institutions and their admins and decides what each admin may do;
 * ADMIN (an institution's alumni office) approves its own alumni and runs what it has been allowed to;
 * ALUMNUS (a member) uses the site.
 */
public enum Role { ALUMNUS, ADMIN, SUPER_ADMIN }
