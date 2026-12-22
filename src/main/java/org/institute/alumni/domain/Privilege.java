package org.institute.alumni.domain;

/** What an institution admin may do. The platform team (super admin) grants these, one by one. */
public enum Privilege {
    MEMBERS("Members", "Approve or turn away registrations from their own institution's alumni"),
    POSTS("Posts", "Read and publish what members post in tools and batch news"),
    EVENTS("Reunions and chapters", "Add and edit reunions and city chapters"),
    MONEY("Funds and money", "Add and edit funds; see pledges"),
    CONTENT("Magazine and home page", "Edit the magazine, people on the move and the home page figures"),
    REPORTS("Reports and exports", "See reports, the activity log and download the alumni list"),
    SETTINGS("Settings", "See the settings page and the tool shelf");

    private final String label;
    private final String detail;

    Privilege(String label, String detail) {
        this.label = label;
        this.detail = detail;
    }

    public String getLabel() { return label; }
    public String getDetail() { return detail; }
}
