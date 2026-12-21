package org.institute.alumni.service;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/** The directory filters, bound straight from the query string. */
public class DirectoryQuery {

    private String name;
    private String programme;
    private Integer year;
    private String city;
    private String country;
    private String company;

    public String getName() { return name; }
    public void setName(String name) { this.name = clean(name); }
    public String getProgramme() { return programme; }
    public void setProgramme(String programme) { this.programme = clean(programme); }
    public Integer getYear() { return year; }
    public void setYear(Integer year) { this.year = year; }
    public String getCity() { return city; }
    public void setCity(String city) { this.city = clean(city); }
    public String getCountry() { return country; }
    public void setCountry(String country) { this.country = clean(country); }
    public String getCompany() { return company; }
    public void setCompany(String company) { this.company = clean(company); }

    private static String clean(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    public boolean isEmpty() {
        return name == null && programme == null && year == null && city == null && country == null && company == null;
    }

    /** The filters as a query string that ends in an ampersand, ready for "page=N" to be added. */
    public String toQueryString() {
        StringBuilder sb = new StringBuilder();
        add(sb, "name", name);
        add(sb, "programme", programme);
        add(sb, "year", year == null ? null : year.toString());
        add(sb, "city", city);
        add(sb, "country", country);
        add(sb, "company", company);
        return sb.toString();
    }

    private static void add(StringBuilder sb, String key, String value) {
        if (value != null) {
            sb.append(key).append('=').append(URLEncoder.encode(value, StandardCharsets.UTF_8)).append('&');
        }
    }
}
