package edu.sst.filmfestivalsubmissionportal.service;

import java.util.LinkedHashSet;
import java.util.Set;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryCreateRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryPageResponse;
import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryPatchRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryReplaceRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryResponse;
import edu.sst.filmfestivalsubmissionportal.entity.FilmEntry;
import edu.sst.filmfestivalsubmissionportal.entity.FilmmakerProfile;
import edu.sst.filmfestivalsubmissionportal.exception.FilmEntryNotFoundException;
import edu.sst.filmfestivalsubmissionportal.exception.FilmmakerProfileNotFoundException;
import edu.sst.filmfestivalsubmissionportal.exception.InvalidRequestException;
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
        validateCreate(request.title(), request.synopsis(), request.tags(), request.ownerId());
        FilmmakerProfile owner = findOwner(request.ownerId());
        FilmEntry entry = new FilmEntry();
        applyValues(entry, request.title(), request.synopsis(), request.tags(), owner);
        return toResponse(entryRepository.save(entry));
    }

    public FilmEntryPageResponse findAll(int page, int size) {
        return toPage(entryRepository.findAll(pageable(page, size)));
    }

    public FilmEntryPageResponse findAll() {
        return findAll(0, 10);
    }

    public FilmEntryPageResponse searchByTag(String tag, int page, int size) {
        String normalizedTag = validateTag(tag);
        return toPage(entryRepository.findDistinctByTag(normalizedTag, pageable(page, size)));
    }

    public FilmEntryPageResponse searchByTag(String tag) {
        return searchByTag(tag, 0, 10);
    }

    public FilmEntryPageResponse findByOwnerId(Long ownerId, int page, int size) {
        findOwner(ownerId);
        return toPage(entryRepository.findByOwner_Id(ownerId, pageable(page, size)));
    }

    public FilmEntryPageResponse findByOwnerId(Long ownerId) {
        return findByOwnerId(ownerId, 0, 10);
    }

    public FilmEntryResponse findById(Long id) {
        return toResponse(entryRepository.findById(id).orElseThrow(() ->
                new FilmEntryNotFoundException("Film entry not found: " + id)));
    }

    public FilmEntryResponse replace(Long id, FilmEntryReplaceRequest request) {
        FilmEntry entry = entryRepository.findById(id).orElseThrow(() ->
                new FilmEntryNotFoundException("Film entry not found: " + id));
        validateCreate(request.title(), request.synopsis(), request.tags(), request.ownerId());
        FilmmakerProfile owner = findOwner(request.ownerId());
        applyValues(entry, request.title(), request.synopsis(), request.tags(), owner);
        return toResponse(entryRepository.save(entry));
    }

    public FilmEntryResponse patch(Long id, FilmEntryPatchRequest request) {
        FilmEntry entry = entryRepository.findById(id).orElseThrow(() ->
                new FilmEntryNotFoundException("Film entry not found: " + id));

        if (request.isTitlePresent()) {
            if (request.getTitle() == null) throw new InvalidRequestException("title must not be null");
            validateTitle(request.getTitle());
            entry.setTitle(request.getTitle().trim());
        }
        if (request.isSynopsisPresent()) {
            if (request.getSynopsis() == null) throw new InvalidRequestException("synopsis must not be null");
            validateSynopsis(request.getSynopsis());
            entry.setSynopsis(request.getSynopsis().trim());
        }
        if (request.isTagsPresent()) {
            if (request.getTags() == null) throw new InvalidRequestException("tags must not be null");
            entry.setTags(normalizeTags(request.getTags()));
        }
        if (request.isOwnerIdPresent()) {
            if (request.getOwnerId() == null) throw new InvalidRequestException("ownerId must not be null");
            if (request.getOwnerId() <= 0) throw new InvalidRequestException("ownerId must be positive");
            entry.setOwner(findOwner(request.getOwnerId()));
        }
        return toResponse(entryRepository.save(entry));
    }

    private Pageable pageable(int page, int size) {
        return PageRequest.of(page, size, Sort.by("id").ascending());
    }

    private FilmEntryPageResponse toPage(Page<FilmEntry> result) {
        var content = result.getContent().stream().map(this::toResponse).toList();
        return new FilmEntryPageResponse(
                content, result.getNumber(), result.getSize(), result.getTotalElements(),
                result.getTotalPages(), result.isFirst(), result.isLast());
    }

    private void validateCreate(String title, String synopsis, Set<String> tags, Long ownerId) {
        validateTitle(title);
        validateSynopsis(synopsis);
        if (tags == null) throw new InvalidRequestException("tags is required");
        normalizeTags(tags);
        if (ownerId == null) throw new InvalidRequestException("ownerId is required");
        if (ownerId <= 0) throw new InvalidRequestException("ownerId must be positive");
    }

    private void validateTitle(String value) {
        if (value == null || value.trim().isEmpty()) throw new InvalidRequestException("title is required");
        int length = value.trim().length();
        if (length < 2 || length > 100) throw new InvalidRequestException("title must be 2 to 100 characters");
    }

    private void validateSynopsis(String value) {
        if (value == null || value.trim().isEmpty()) throw new InvalidRequestException("synopsis is required");
        int length = value.trim().length();
        if (length < 5 || length > 1000) throw new InvalidRequestException("synopsis must be 5 to 1000 characters");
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

    private FilmmakerProfile findOwner(Long ownerId) {
        if (ownerId == null) throw new InvalidRequestException("ownerId is required");
        if (ownerId <= 0) throw new InvalidRequestException("ownerId must be positive");
        return profileRepository.findById(ownerId).orElseThrow(() ->
                new FilmmakerProfileNotFoundException("Filmmaker profile not found: " + ownerId));
    }

    private void applyValues(FilmEntry entry, String title, String synopsis,
                             Set<String> tags, FilmmakerProfile owner) {
        entry.setTitle(title.trim());
        entry.setSynopsis(synopsis.trim());
        entry.setTags(normalizeTags(tags));
        entry.setOwner(owner);
    }

    private FilmEntryResponse toResponse(FilmEntry entry) {
        return new FilmEntryResponse(
                entry.getId(), entry.getTitle(), entry.getSynopsis(),
                new LinkedHashSet<>(entry.getTags()), entry.getOwner().getId());
    }
}
