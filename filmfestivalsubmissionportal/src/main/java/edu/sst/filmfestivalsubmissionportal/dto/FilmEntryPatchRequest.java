package edu.sst.filmfestivalsubmissionportal.dto;

import java.util.Set;

import com.fasterxml.jackson.annotation.JsonSetter;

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
}
