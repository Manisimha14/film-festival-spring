package edu.sst.filmfestivalsubmissionportal.dto;

import java.util.Set;

import com.fasterxml.jackson.annotation.JsonSetter;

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
}
