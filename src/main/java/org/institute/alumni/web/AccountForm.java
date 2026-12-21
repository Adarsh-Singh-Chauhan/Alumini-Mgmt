package org.institute.alumni.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class AccountForm {

    @NotBlank(message = "Which city do you live in?")
    @Size(max = 80)
    private String city;

    @NotBlank(message = "Which country do you live in?")
    @Size(max = 80)
    private String country;

    @Size(max = 120)
    private String roleTitle;

    @Size(max = 120)
    private String company;

    @Size(max = 80)
    private String hostel;

    @Size(max = 40)
    private String phone;

    @Size(max = 1200, message = "Please keep this under 1,200 characters")
    private String bio;

    private boolean showEmail;
    private boolean showPhone;

    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }
    public String getCountry() { return country; }
    public void setCountry(String country) { this.country = country; }
    public String getRoleTitle() { return roleTitle; }
    public void setRoleTitle(String roleTitle) { this.roleTitle = roleTitle; }
    public String getCompany() { return company; }
    public void setCompany(String company) { this.company = company; }
    public String getHostel() { return hostel; }
    public void setHostel(String hostel) { this.hostel = hostel; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getBio() { return bio; }
    public void setBio(String bio) { this.bio = bio; }
    public boolean isShowEmail() { return showEmail; }
    public void setShowEmail(boolean showEmail) { this.showEmail = showEmail; }
    public boolean isShowPhone() { return showPhone; }
    public void setShowPhone(boolean showPhone) { this.showPhone = showPhone; }
}
