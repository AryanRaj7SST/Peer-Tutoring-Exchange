package edu.sst.peertutoringexchange.service;

import edu.sst.peertutoringexchange.dto.TutorProfileCreateRequest;
import edu.sst.peertutoringexchange.dto.TutorProfilePatchRequest;
import edu.sst.peertutoringexchange.dto.TutorProfileReplaceRequest;
import edu.sst.peertutoringexchange.dto.TutorProfileResponse;
import edu.sst.peertutoringexchange.entity.TutorProfile;
import edu.sst.peertutoringexchange.repository.TutorProfileRepository;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly = true)
public class TutorProfileService {

    private final TutorProfileRepository profileRepository;

    public TutorProfileService(TutorProfileRepository profileRepository) {
        this.profileRepository = profileRepository;
    }

    @Transactional
    public TutorProfileResponse create(TutorProfileCreateRequest request) {
        String normalizedEmail = normalizeEmail(request.email());
        ensureEmailAvailable(normalizedEmail, null);

        TutorProfile profile = new TutorProfile(
                request.name().trim(),
                normalizedEmail,
                request.bio().trim(),
                normalizeTags(request.subjectTags())
        );

        TutorProfile saved = profileRepository.save(profile);
        return toResponse(saved);
    }

    public List<TutorProfileResponse> findAll() {
        return profileRepository.findAll()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public TutorProfileResponse findById(Long id) {
        TutorProfile profile = getProfileOrThrow(id);
        return toResponse(profile);
    }

    @Transactional
    public TutorProfileResponse replace(Long id, TutorProfileReplaceRequest request) {
        TutorProfile profile = getProfileOrThrow(id);
        String normalizedEmail = normalizeEmail(request.email());
        ensureEmailAvailable(normalizedEmail, id);

        profile.setName(request.name().trim());
        profile.setEmail(normalizedEmail);
        profile.setBio(request.bio().trim());
        profile.setSubjectTags(normalizeTags(request.subjectTags()));

        TutorProfile saved = profileRepository.save(profile);
        return toResponse(saved);
    }

    @Transactional
    public TutorProfileResponse patch(Long id, TutorProfilePatchRequest request) {
        TutorProfile profile = getProfileOrThrow(id);

        if (request.name() != null) {
            profile.setName(request.name().trim());
        }
        if (request.email() != null) {
            String normalizedEmail = normalizeEmail(request.email());
            ensureEmailAvailable(normalizedEmail, id);
            profile.setEmail(normalizedEmail);
        }
        if (request.bio() != null) {
            profile.setBio(request.bio().trim());
        }
        if (request.subjectTags() != null) {
            profile.setSubjectTags(normalizeTags(request.subjectTags()));
        }

        TutorProfile saved = profileRepository.save(profile);
        return toResponse(saved);
    }

    public List<TutorProfileResponse> searchByTag(String tag) {
        if (tag == null || tag.isBlank()) {
            return List.of();
        }
        return profileRepository.findDistinctByTag(tag.trim().toLowerCase(Locale.ROOT))
                .stream()
                .map(this::toResponse)
                .toList();
    }

    private TutorProfile getProfileOrThrow(Long id) {
        return profileRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Tutor profile not found: " + id
                ));
    }

    private void ensureEmailAvailable(String email, Long currentProfileId) {
        Optional<TutorProfile> existing = profileRepository.findByEmailIgnoreCase(email);
        if (existing.isPresent() && !existing.get().getId().equals(currentProfileId)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Email is already in use: " + email
            );
        }
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private Set<String> normalizeTags(Set<String> tags) {
        Set<String> normalized = new LinkedHashSet<>();
        for (String tag : tags) {
            normalized.add(tag.trim().toLowerCase(Locale.ROOT));
        }
        return normalized;
    }

    private TutorProfileResponse toResponse(TutorProfile profile) {
        return new TutorProfileResponse(
                profile.getId(),
                profile.getName(),
                profile.getEmail(),
                profile.getBio(),
                new LinkedHashSet<>(profile.getSubjectTags())
        );
    }
}
