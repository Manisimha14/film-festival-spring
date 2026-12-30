package edu.sst.filmfestivalsubmissionportal.dto;

import java.util.Set;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record FilmEntryReplaceRequest(
        @NotBlank @Size(min = 2, max = 100) String title,
        @NotBlank @Size(min = 5, max = 1000) String synopsis,
        @NotNull @Size(max = 10) Set<@NotBlank @Size(min = 1, max = 40) String> tags,
        @NotNull @Positive Long ownerId) {
}
