package edu.sst.filmfestivalsubmissionportal.dto;

import java.util.Set;

import com.fasterxml.jackson.annotation.JsonSetter;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

public class FilmmakerProfilePatchRequest {
    private String name;
    private String email;
    private String bio;
    private Set<String> tags;
    private boolean namePresent;
    private boolean emailPresent;
    private boolean bioPresent;
    private boolean tagsPresent;

    public String getName() { return name; }
    @JsonSetter("name")
    public void setName(String name) { this.name = name; this.namePresent = true; }
    public String getEmail() { return email; }
    @JsonSetter("email")
    public void setEmail(String email) { this.email = email; this.emailPresent = true; }
    public String getBio() { return bio; }
    @JsonSetter("bio")
    public void setBio(String bio) { this.bio = bio; this.bioPresent = true; }
    public Set<String> getTags() { return tags; }
    @JsonSetter("tags")
    public void setTags(Set<String> tags) { this.tags = tags; this.tagsPresent = true; }

    public boolean isNamePresent() { return namePresent; }
    public boolean isEmailPresent() { return emailPresent; }
    public boolean isBioPresent() { return bioPresent; }
    public boolean isTagsPresent() { return tagsPresent; }

    @AssertTrue(message = "name must not be null when supplied")
    public boolean isNameValid() {
        if (!namePresent) return true;
        if (name == null) return false;
        String trimmed = name.trim();
        return trimmed.length() >= 2 && trimmed.length() <= 100;
    }

    @AssertTrue(message = "email must not be null when supplied")
    public boolean isEmailValid() {
        if (!emailPresent) return true;
        if (email == null) return false;
        String trimmed = email.trim();
        return trimmed.length() <= 254 && trimmed.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    }

    @AssertTrue(message = "bio must not be null when supplied")
    public boolean isBioValid() {
        if (!bioPresent) return true;
        if (bio == null) return false;
        String trimmed = bio.trim();
        return trimmed.length() >= 5 && trimmed.length() <= 1000;
    }

    @AssertTrue(message = "tags must not be null when supplied")
    public boolean isTagsValid() {
        if (!tagsPresent) return true;
        if (tags == null) return false;
        if (tags.size() > 10) return false;
        for (String tag : tags) {
            if (tag == null) return false;
            String trimmed = tag.trim();
            if (trimmed.isEmpty() || trimmed.length() > 40) return false;
        }
        return true;
    }
}
