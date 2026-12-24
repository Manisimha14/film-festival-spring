package edu.sst.filmfestivalsubmissionportal.service;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import edu.sst.filmfestivalsubmissionportal.dto.FilmmakerProfileCreateRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmmakerProfilePatchRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmmakerProfileReplaceRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmmakerProfileResponse;
import edu.sst.filmfestivalsubmissionportal.entity.FilmmakerProfile;
import edu.sst.filmfestivalsubmissionportal.repository.FilmmakerProfileRepository;

@Service
public class FilmmakerProfileService {
    private final FilmmakerProfileRepository repository;

    public FilmmakerProfileService(FilmmakerProfileRepository repository) {
        this.repository = repository;
    }

    public FilmmakerProfileResponse create(FilmmakerProfileCreateRequest request) {
        requireCreateFields(request.name(), request.email(), request.bio(), request.tags());
        checkEmailAvailable(request.email(), null);
        FilmmakerProfile profile = new FilmmakerProfile();
        applyValues(profile, request.name(), request.email(), request.bio(), request.tags());
        return toResponse(repository.save(profile));
    }

    public List<FilmmakerProfileResponse> findAll() {
        return repository.findAll().stream().map(this::toResponse).toList();
    }

    public FilmmakerProfileResponse findById(Long id) {
        return toResponse(repository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Filmmaker profile not found")));
    }

    public FilmmakerProfileResponse replace(Long id, FilmmakerProfileReplaceRequest request) {
        FilmmakerProfile profile = repository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Filmmaker profile not found"));
        requireCreateFields(request.name(), request.email(), request.bio(), request.tags());
        checkEmailAvailable(request.email(), id);
        applyValues(profile, request.name(), request.email(), request.bio(), request.tags());
        return toResponse(repository.save(profile));
    }

    public FilmmakerProfileResponse patch(Long id, FilmmakerProfilePatchRequest request) {
        FilmmakerProfile profile = repository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Filmmaker profile not found"));

        if (request.isNamePresent() && request.getName() != null) {
            requireText(request.getName(), "name");
            profile.setName(request.getName().trim());
        }
        if (request.isEmailPresent() && request.getEmail() != null) {
            requireText(request.getEmail(), "email");
            checkEmailAvailable(request.getEmail(), id);
            profile.setEmail(request.getEmail().trim());
        }
        if (request.isBioPresent() && request.getBio() != null) {
            requireText(request.getBio(), "bio");
            profile.setBio(request.getBio().trim());
        }
        if (request.isTagsPresent() && request.getTags() != null) {
            profile.setTags(normalizeTags(request.getTags()));
        }
        return toResponse(repository.save(profile));
    }

    public List<FilmmakerProfileResponse> searchByTag(String tag) {
        requireText(tag, "tag");
        return repository.findDistinctByTag(tag.trim()).stream().map(this::toResponse).toList();
    }

    private void requireCreateFields(String name, String email, String bio, Set<String> tags) {
        requireText(name, "name");
        requireText(email, "email");
        requireText(bio, "bio");
        if (tags == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "tags is required");
        }
    }

    private void requireText(String value, String field) {
        if (value == null || value.trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, field + " is required");
        }
    }

    private void checkEmailAvailable(String email, Long excludedId) {
        repository.findByEmailIgnoreCase(email.trim()).ifPresent(existing -> {
            if (excludedId == null || !excludedId.equals(existing.getId())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already exists");
            }
        });
    }

    private void applyValues(FilmmakerProfile profile, String name, String email, String bio, Set<String> tags) {
        profile.setName(name.trim());
        profile.setEmail(email.trim());
        profile.setBio(bio.trim());
        profile.setTags(normalizeTags(tags));
    }

    private Set<String> normalizeTags(Set<String> tags) {
        Set<String> normalized = new LinkedHashSet<>();
        for (String tag : tags) {
            if (tag == null || tag.trim().isEmpty()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tags cannot contain blank values");
            }
            normalized.add(tag.trim());
        }
        return normalized;
    }

    private FilmmakerProfileResponse toResponse(FilmmakerProfile profile) {
        return new FilmmakerProfileResponse(
                profile.getId(), profile.getName(), profile.getEmail(), profile.getBio(),
                new LinkedHashSet<>(profile.getTags()));
    }
}
