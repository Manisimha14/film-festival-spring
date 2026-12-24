package edu.sst.filmfestivalsubmissionportal.service;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryCreateRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryPatchRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryReplaceRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryResponse;
import edu.sst.filmfestivalsubmissionportal.entity.FilmEntry;
import edu.sst.filmfestivalsubmissionportal.entity.FilmmakerProfile;
import edu.sst.filmfestivalsubmissionportal.repository.FilmEntryRepository;
import edu.sst.filmfestivalsubmissionportal.repository.FilmmakerProfileRepository;

@Service
public class FilmEntryService {
    private final FilmEntryRepository entryRepository;
    private final FilmmakerProfileRepository profileRepository;

    public FilmEntryService(FilmEntryRepository entryRepository,
                            FilmmakerProfileRepository profileRepository) {
        this.entryRepository = entryRepository;
        this.profileRepository = profileRepository;
    }

    public FilmEntryResponse create(FilmEntryCreateRequest request) {
        requireCreateFields(request.title(), request.synopsis(), request.tags(), request.ownerId());
        FilmmakerProfile owner = findOwner(request.ownerId());
        FilmEntry entry = new FilmEntry();
        applyValues(entry, request.title(), request.synopsis(), request.tags(), owner);
        return toResponse(entryRepository.save(entry));
    }

    public List<FilmEntryResponse> findAll() {
        return entryRepository.findAll().stream().map(this::toResponse).toList();
    }

    public FilmEntryResponse findById(Long id) {
        return toResponse(entryRepository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Film entry not found")));
    }

    public FilmEntryResponse replace(Long id, FilmEntryReplaceRequest request) {
        FilmEntry entry = entryRepository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Film entry not found"));
        requireCreateFields(request.title(), request.synopsis(), request.tags(), request.ownerId());
        FilmmakerProfile owner = findOwner(request.ownerId());
        applyValues(entry, request.title(), request.synopsis(), request.tags(), owner);
        return toResponse(entryRepository.save(entry));
    }

    public FilmEntryResponse patch(Long id, FilmEntryPatchRequest request) {
        FilmEntry entry = entryRepository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Film entry not found"));

        if (request.isTitlePresent() && request.getTitle() != null) {
            requireText(request.getTitle(), "title");
            entry.setTitle(request.getTitle().trim());
        }
        if (request.isSynopsisPresent() && request.getSynopsis() != null) {
            requireText(request.getSynopsis(), "synopsis");
            entry.setSynopsis(request.getSynopsis().trim());
        }
        if (request.isTagsPresent() && request.getTags() != null) {
            entry.setTags(normalizeTags(request.getTags()));
        }
        if (request.isOwnerIdPresent() && request.getOwnerId() != null) {
            entry.setOwner(findOwner(request.getOwnerId()));
        }
        return toResponse(entryRepository.save(entry));
    }

    public List<FilmEntryResponse> searchByTag(String tag) {
        requireText(tag, "tag");
        return entryRepository.findDistinctByTag(tag.trim()).stream().map(this::toResponse).toList();
    }

    public List<FilmEntryResponse> findByOwnerId(Long ownerId) {
        findOwner(ownerId);
        return entryRepository.findByOwner_Id(ownerId).stream().map(this::toResponse).toList();
    }

    private void requireCreateFields(String title, String synopsis, Set<String> tags, Long ownerId) {
        requireText(title, "title");
        requireText(synopsis, "synopsis");
        if (tags == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "tags is required");
        }
        if (ownerId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "ownerId is required");
        }
    }

    private void requireText(String value, String field) {
        if (value == null || value.trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, field + " is required");
        }
    }

    private FilmmakerProfile findOwner(Long ownerId) {
        if (ownerId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "ownerId is required");
        }
        return profileRepository.findById(ownerId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Filmmaker profile not found"));
    }

    private void applyValues(FilmEntry entry, String title, String synopsis,
                             Set<String> tags, FilmmakerProfile owner) {
        entry.setTitle(title.trim());
        entry.setSynopsis(synopsis.trim());
        entry.setTags(normalizeTags(tags));
        entry.setOwner(owner);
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

    private FilmEntryResponse toResponse(FilmEntry entry) {
        return new FilmEntryResponse(
                entry.getId(), entry.getTitle(), entry.getSynopsis(),
                new LinkedHashSet<>(entry.getTags()), entry.getOwner().getId());
    }
}
