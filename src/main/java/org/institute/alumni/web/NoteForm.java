package org.institute.alumni.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class NoteForm {

    @NotBlank(message = "Write a line or two for your class")
    @Size(max = 600, message = "Please keep the note under 600 characters")
    private String text;

    public String getText() { return text; }
    public void setText(String text) { this.text = text; }
}
