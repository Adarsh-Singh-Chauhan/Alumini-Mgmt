package org.institute.alumni.web;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;

/** What a member or the office types to add something to a tool. Each tool shows only the fields it uses. */
public class EntryForm {

    @NotBlank(message = "Please fill this in")
    @Size(max = 140, message = "Keep this under 140 characters")
    private String title;

    @Size(max = 2000, message = "Keep this under 2,000 characters")
    private String body;

    @Size(max = 120, message = "Keep this under 120 characters")
    private String tag;

    @Size(max = 120, message = "Keep this under 120 characters")
    private String place;

    @Size(max = 300, message = "That link is too long")
    @Pattern(regexp = "^$|https?://\\S+", message = "A link must start with http:// or https://")
    private String link;

    @Min(value = 1, message = "Enter an amount in whole rupees")
    @Max(value = 1_000_000_000L, message = "That amount is too large for this ledger")
    private Long amount;

    private String direction = "out";

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate onDate;

    @Size(max = 1200, message = "Too many choices")
    private String options;

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getBody() { return body; }
    public void setBody(String body) { this.body = body; }
    public String getTag() { return tag; }
    public void setTag(String tag) { this.tag = tag; }
    public String getPlace() { return place; }
    public void setPlace(String place) { this.place = place; }
    public String getLink() { return link; }
    public void setLink(String link) { this.link = link; }
    public Long getAmount() { return amount; }
    public void setAmount(Long amount) { this.amount = amount; }
    public String getDirection() { return direction; }
    public void setDirection(String direction) { this.direction = direction; }
    public LocalDate getOnDate() { return onDate; }
    public void setOnDate(LocalDate onDate) { this.onDate = onDate; }
    public String getOptions() { return options; }
    public void setOptions(String options) { this.options = options; }
}
