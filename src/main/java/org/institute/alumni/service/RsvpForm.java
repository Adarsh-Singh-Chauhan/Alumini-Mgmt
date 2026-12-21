package org.institute.alumni.service;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class RsvpForm {

    @NotBlank(message = "Please give your name")
    @Size(max = 120)
    private String name;

    @NotBlank(message = "Give an email address")
    @Email(message = "That does not look like an email address")
    @Size(max = 160)
    private String email;

    private boolean attending = true;

    @Min(value = 0, message = "Guests cannot be fewer than none")
    @Max(value = 4, message = "Up to four guests, please")
    private int guests;

    private boolean needsHostelRoom;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public boolean isAttending() { return attending; }
    public void setAttending(boolean attending) { this.attending = attending; }
    public int getGuests() { return guests; }
    public void setGuests(int guests) { this.guests = guests; }
    public boolean isNeedsHostelRoom() { return needsHostelRoom; }
    public void setNeedsHostelRoom(boolean needsHostelRoom) { this.needsHostelRoom = needsHostelRoom; }
}
