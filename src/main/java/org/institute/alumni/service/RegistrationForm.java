package org.institute.alumni.service;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class RegistrationForm {

    @NotBlank(message = "Please give your full name")
    @Size(max = 120)
    private String fullName;

    @NotNull(message = "Choose your college or school")
    private Long institutionId;

    @NotNull(message = "Choose your programme")
    private Long programmeId;

    @NotNull(message = "Give your batch year")
    @Min(value = 1960, message = "That year looks too early")
    @Max(value = 2100, message = "That year looks too late")
    private Integer batchYear;

    @NotBlank(message = "Give your roll number or membership number")
    @Size(max = 40)
    private String rollNumber;

    @NotBlank(message = "Give an email address")
    @Email(message = "That does not look like an email address")
    @Size(max = 160)
    private String email;

    /** Optional. A member who gives one can sign in with it in place of the email. */
    @Size(max = 20, message = "That number is too long")
    private String mobile;

    @NotBlank(message = "Which city do you live in?")
    @Size(max = 80)
    private String city;

    @NotBlank(message = "Which country do you live in?")
    @Size(max = 80)
    private String country;

    /** Checked by the controller: a visitor who registers with Google has no password to choose. */
    private String password;

    public Long getInstitutionId() { return institutionId; }
    public void setInstitutionId(Long institutionId) { this.institutionId = institutionId; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public Long getProgrammeId() { return programmeId; }
    public void setProgrammeId(Long programmeId) { this.programmeId = programmeId; }
    public Integer getBatchYear() { return batchYear; }
    public void setBatchYear(Integer batchYear) { this.batchYear = batchYear; }
    public String getRollNumber() { return rollNumber; }
    public void setRollNumber(String rollNumber) { this.rollNumber = rollNumber; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getMobile() { return mobile; }
    public void setMobile(String mobile) { this.mobile = mobile; }
    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }
    public String getCountry() { return country; }
    public void setCountry(String country) { this.country = country; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
}
