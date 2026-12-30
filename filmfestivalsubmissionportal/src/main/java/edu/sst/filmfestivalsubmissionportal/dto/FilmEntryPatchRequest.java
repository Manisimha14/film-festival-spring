package edu.sst.filmfestivalsubmissionportal.dto;

import java.util.Set;

import com.fasterxml.jackson.annotation.JsonSetter;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Size;

public class FilmEntryPatchRequest {
    private String title;
    private String synopsis;
    private Set<String> tags;
    private Long ownerId;
    private boolean titlePresent;
    private boolean synopsisPresent;
    private boolean tagsPresent;
    private boolean ownerIdPresent;

    public String getTitle() { return title; }
    @JsonSetter("title")
    public void setTitle(String title) { this.title = title; this.titlePresent = true; }
    public String getSynopsis() { return synopsis; }
    @JsonSetter("synopsis")
    public void setSynopsis(String synopsis) { this.synopsis = synopsis; this.synopsisPresent = true; }
    public Set<String> getTags() { return tags; }
    @JsonSetter("tags")
    public void setTags(Set<String> tags) { this.tags = tags; this.tagsPresent = true; }
    public Long getOwnerId() { return ownerId; }
    @JsonSetter("ownerId")
    public void setOwnerId(Long ownerId) { this.ownerId = ownerId; this.ownerIdPresent = true; }

    public boolean isTitlePresent() { return titlePresent; }
    public boolean isSynopsisPresent() { return synopsisPresent; }
    public boolean isTagsPresent() { return tagsPresent; }
    public boolean isOwnerIdPresent() { return ownerIdPresent; }

    @AssertTrue(message = "title must not be null when supplied")
    public boolean isTitleValid() {
        if (!titlePresent) return true;
        if (title == null) return false;
        String trimmed = title.trim();
        return trimmed.length() >= 2 && trimmed.length() <= 100;
    }

    @AssertTrue(message = "synopsis must not be null when supplied")
    public boolean isSynopsisValid() {
        if (!synopsisPresent) return true;
        if (synopsis == null) return false;
        String trimmed = synopsis.trim();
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

    @AssertTrue(message = "ownerId must be a positive integer")
    public boolean isOwnerIdValid() {
        if (!ownerIdPresent) return true;
        return ownerId != null && ownerId > 0;
    }
}
