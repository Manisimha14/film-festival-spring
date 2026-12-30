package edu.sst.filmfestivalsubmissionportal.service;

import java.util.LinkedHashSet;
import java.util.Set;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import edu.sst.filmfestivalsubmissionportal.dto.FilmmakerProfileCreateRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmmakerProfilePageResponse;
import edu.sst.filmfestivalsubmissionportal.dto.FilmmakerProfilePatchRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmmakerProfileReplaceRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmmakerProfileResponse;
import edu.sst.filmfestivalsubmissionportal.entity.FilmmakerProfile;
import edu.sst.filmfestivalsubmissionportal.exception.DuplicateFilmmakerProfileEmailException;
import edu.sst.filmfestivalsubmissionportal.exception.FilmmakerProfileNotFoundException;
import edu.sst.filmfestivalsubmissionportal.exception.InvalidRequestException;
import edu.sst.filmfestivalsubmissionportal.repository.FilmmakerProfileRepository;

@Service
public class FilmmakerProfileService {
    private final FilmmakerProfileRepository repository;

    public FilmmakerProfileService(FilmmakerProfileRepository repository) {
        this.repository = repository;
    }

    public FilmmakerProfileResponse create(FilmmakerProfileCreateRequest request) {
        validateCreate(request.name(), request.email(), request.bio(), request.tags());
        checkEmailAvailable(request.email(), null);
        FilmmakerProfile profile = new FilmmakerProfile();
        applyValues(profile, request.name(), request.email(), request.bio(), request.tags());
        return toResponse(save(profile));
    }

    public FilmmakerProfilePageResponse findAll(int page, int size) {
        return toPage(repository.findAll(pageable(page, size)));
    }

    public FilmmakerProfilePageResponse findAll() {
        return findAll(0, 10);
    }

    public FilmmakerProfilePageResponse searchByTag(String tag, int page, int size) {
        String normalizedTag = validateTag(tag);
        return toPage(repository.findDistinctByTag(normalizedTag, pageable(page, size)));
    }

    public FilmmakerProfilePageResponse searchByTag(String tag) {
        return searchByTag(tag, 0, 10);
    }

    public FilmmakerProfileResponse findById(Long id) {
        return toResponse(repository.findById(id).orElseThrow(() ->
                new FilmmakerProfileNotFoundException("Filmmaker profile not found: " + id)));
    }

    public FilmmakerProfileResponse replace(Long id, FilmmakerProfileReplaceRequest request) {
        FilmmakerProfile profile = repository.findById(id).orElseThrow(() ->
                new FilmmakerProfileNotFoundException("Filmmaker profile not found: " + id));
        validateCreate(request.name(), request.email(), request.bio(), request.tags());
        checkEmailAvailable(request.email(), id);
        applyValues(profile, request.name(), request.email(), request.bio(), request.tags());
        return toResponse(save(profile));
    }

    public FilmmakerProfileResponse patch(Long id, FilmmakerProfilePatchRequest request) {
        FilmmakerProfile profile = repository.findById(id).orElseThrow(() ->
                new FilmmakerProfileNotFoundException("Filmmaker profile not found: " + id));

        if (request.isNamePresent()) {
            if (request.getName() == null) throw new InvalidRequestException("name must not be null");
            validateName(request.getName());
            profile.setName(request.getName().trim());
        }
        if (request.isEmailPresent()) {
            if (request.getEmail() == null) throw new InvalidRequestException("email must not be null");
            validateEmail(request.getEmail());
            checkEmailAvailable(request.getEmail(), id);
            profile.setEmail(request.getEmail().trim());
        }
        if (request.isBioPresent()) {
            if (request.getBio() == null) throw new InvalidRequestException("bio must not be null");
            validateBio(request.getBio());
            profile.setBio(request.getBio().trim());
        }
        if (request.isTagsPresent()) {
            if (request.getTags() == null) throw new InvalidRequestException("tags must not be null");
            profile.setTags(normalizeTags(request.getTags()));
        }
        return toResponse(save(profile));
    }

    private Pageable pageable(int page, int size) {
        return PageRequest.of(page, size, Sort.by("id").ascending());
    }

    private FilmmakerProfilePageResponse toPage(Page<FilmmakerProfile> result) {
        var content = result.getContent().stream().map(this::toResponse).toList();
        return new FilmmakerProfilePageResponse(
                content, result.getNumber(), result.getSize(), result.getTotalElements(),
                result.getTotalPages(), result.isFirst(), result.isLast());
    }

    private void validateCreate(String name, String email, String bio, Set<String> tags) {
        validateName(name);
        validateEmail(email);
        validateBio(bio);
        if (tags == null) throw new InvalidRequestException("tags is required");
        normalizeTags(tags);
    }

    private void validateName(String value) {
        if (value == null || value.trim().isEmpty()) throw new InvalidRequestException("name is required");
        int length = value.trim().length();
        if (length < 2 || length > 100) throw new InvalidRequestException("name must be 2 to 100 characters");
    }

    private void validateEmail(String value) {
        if (value == null || value.trim().isEmpty()) throw new InvalidRequestException("email is required");
        String email = value.trim();
        if (email.length() > 254 || !email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$"))
            throw new InvalidRequestException("email must be a valid email address");
    }

    private void validateBio(String value) {
        if (value == null || value.trim().isEmpty()) throw new InvalidRequestException("bio is required");
        int length = value.trim().length();
        if (length < 5 || length > 1000) throw new InvalidRequestException("bio must be 5 to 1000 characters");
    }

    private String validateTag(String tag) {
        if (tag == null || tag.trim().isEmpty()) throw new InvalidRequestException("tag is required");
        String normalized = tag.trim();
        if (normalized.length() > 40) throw new InvalidRequestException("tag must be 1 to 40 characters");
        return normalized;
    }

    private Set<String> normalizeTags(Set<String> tags) {
        if (tags.size() > 10) throw new InvalidRequestException("tags must contain at most 10 values");
        Set<String> normalized = new LinkedHashSet<>();
        for (String tag : tags) {
            if (tag == null || tag.trim().isEmpty()) throw new InvalidRequestException("tags cannot contain blank values");
            String value = tag.trim();
            if (value.length() > 40) throw new InvalidRequestException("tags values must be 1 to 40 characters");
            normalized.add(value);
        }
        return normalized;
    }

    private void checkEmailAvailable(String email, Long excludedId) {
        repository.findByEmailIgnoreCase(email.trim()).ifPresent(existing -> {
            if (excludedId == null || !excludedId.equals(existing.getId()))
                throw new DuplicateFilmmakerProfileEmailException("Email already belongs to another profile");
        });
    }

    private void applyValues(FilmmakerProfile profile, String name, String email, String bio, Set<String> tags) {
        profile.setName(name.trim());
        profile.setEmail(email.trim());
        profile.setBio(bio.trim());
        profile.setTags(normalizeTags(tags));
    }

    private FilmmakerProfile save(FilmmakerProfile profile) {
        try {
            return repository.saveAndFlush(profile);
        } catch (DataIntegrityViolationException exception) {
            throw new DuplicateFilmmakerProfileEmailException("Email already belongs to another profile");
        }
    }

    private FilmmakerProfileResponse toResponse(FilmmakerProfile profile) {
        return new FilmmakerProfileResponse(
                profile.getId(), profile.getName(), profile.getEmail(), profile.getBio(),
                new LinkedHashSet<>(profile.getTags()));
    }
}
