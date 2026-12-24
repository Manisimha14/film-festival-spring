package edu.sst.filmfestivalsubmissionportal.dto;

import java.util.Set;

public record FilmmakerProfileReplaceRequest(String name, String email, String bio, Set<String> tags) {
}
