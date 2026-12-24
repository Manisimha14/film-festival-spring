package edu.sst.filmfestivalsubmissionportal.dto;

import java.util.Set;

public record FilmEntryReplaceRequest(String title, String synopsis, Set<String> tags, Long ownerId) {
}
