package edu.sst.filmfestivalsubmissionportal.dto;

import java.util.Set;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record FilmmakerProfileReplaceRequest(
        @NotBlank @Size(min = 2, max = 100) String name,
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Size(min = 5, max = 1000) String bio,
        @NotNull @Size(max = 10) Set<@NotBlank @Size(min = 1, max = 40) String> tags) {
}
