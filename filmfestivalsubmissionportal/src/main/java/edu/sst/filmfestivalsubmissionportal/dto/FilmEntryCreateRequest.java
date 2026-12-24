package edu.sst.filmfestivalsubmissionportal.dto;

import java.util.Set;

public record FilmEntryCreateRequest(String title, String synopsis, Set<String> tags, Long ownerId) {
}
