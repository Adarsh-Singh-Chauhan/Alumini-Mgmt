package org.institute.alumni.service;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class PledgeForm {

    @NotBlank(message = "Please give your name")
    @Size(max = 120)
    private String name;

    @NotBlank(message = "Give an email address")
    @Email(message = "That does not look like an email address")
    @Size(max = 160)
    private String email;

    @NotNull(message = "Give an amount in rupees")
    @Min(value = 500, message = "The smallest pledge is \u20B9500")
    @Max(value = 5_00_00_000, message = "For gifts above \u20B95 crore, please write to the office")
    private Long amountRupees;

    @Size(max = 400, message = "Please keep the note under 400 characters")
    private String note;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public Long getAmountRupees() { return amountRupees; }
    public void setAmountRupees(Long amountRupees) { this.amountRupees = amountRupees; }
    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
}
