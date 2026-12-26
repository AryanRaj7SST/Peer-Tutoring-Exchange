package edu.sst.peertutoringexchange.service;

import edu.sst.peertutoringexchange.dto.TutoringOfferCreateRequest;
import edu.sst.peertutoringexchange.dto.TutoringOfferPatchRequest;
import edu.sst.peertutoringexchange.dto.TutoringOfferReplaceRequest;
import edu.sst.peertutoringexchange.dto.TutoringOfferResponse;
import edu.sst.peertutoringexchange.entity.TutorProfile;
import edu.sst.peertutoringexchange.entity.TutoringOffer;
import edu.sst.peertutoringexchange.repository.TutorProfileRepository;
import edu.sst.peertutoringexchange.repository.TutoringOfferRepository;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly = true)
public class TutoringOfferService {

    private final TutoringOfferRepository offerRepository;
    private final TutorProfileRepository profileRepository;

    public TutoringOfferService(
            TutoringOfferRepository offerRepository,
            TutorProfileRepository profileRepository
    ) {
        this.offerRepository = offerRepository;
        this.profileRepository = profileRepository;
    }

    @Transactional
    public TutoringOfferResponse create(TutoringOfferCreateRequest request) {
        TutorProfile owner = getOwnerOrThrow(request.ownerId());

        TutoringOffer offer = new TutoringOffer(
                request.title().trim(),
                request.description().trim(),
                normalizeTags(request.topicTags()),
                owner
        );

        TutoringOffer saved = offerRepository.save(offer);
        return toResponse(saved);
    }

    public List<TutoringOfferResponse> findAll() {
        return offerRepository.findAll()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public TutoringOfferResponse findById(Long id) {
        TutoringOffer offer = getOfferOrThrow(id);
        return toResponse(offer);
    }

    @Transactional
    public TutoringOfferResponse replace(Long id, TutoringOfferReplaceRequest request) {
        TutoringOffer offer = getOfferOrThrow(id);
        TutorProfile owner = getOwnerOrThrow(request.ownerId());

        offer.setTitle(request.title().trim());
        offer.setDescription(request.description().trim());
        offer.setTopicTags(normalizeTags(request.topicTags()));
        offer.setOwner(owner);

        TutoringOffer saved = offerRepository.save(offer);
        return toResponse(saved);
    }

    @Transactional
    public TutoringOfferResponse patch(Long id, TutoringOfferPatchRequest request) {
        TutoringOffer offer = getOfferOrThrow(id);

        if (request.title() != null) {
            offer.setTitle(request.title().trim());
        }
        if (request.description() != null) {
            offer.setDescription(request.description().trim());
        }
        if (request.topicTags() != null) {
            offer.setTopicTags(normalizeTags(request.topicTags()));
        }
        if (request.ownerId() != null) {
            offer.setOwner(getOwnerOrThrow(request.ownerId()));
        }

        TutoringOffer saved = offerRepository.save(offer);
        return toResponse(saved);
    }

    public List<TutoringOfferResponse> searchByTag(String tag) {
        if (tag == null || tag.isBlank()) {
            return List.of();
        }
        return offerRepository.findDistinctByTag(tag.trim().toLowerCase(Locale.ROOT))
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public List<TutoringOfferResponse> findByOwnerId(Long ownerId) {
        if (!profileRepository.existsById(ownerId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Tutor profile not found: " + ownerId
            );
        }
        return offerRepository.findByOwner_Id(ownerId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    private TutoringOffer getOfferOrThrow(Long id) {
        return offerRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Tutoring offer not found: " + id
                ));
    }

    private TutorProfile getOwnerOrThrow(Long ownerId) {
        return profileRepository.findById(ownerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Tutor profile not found: " + ownerId
                ));
    }

    private Set<String> normalizeTags(Set<String> tags) {
        Set<String> normalized = new LinkedHashSet<>();
        for (String tag : tags) {
            normalized.add(tag.trim().toLowerCase(Locale.ROOT));
        }
        return normalized;
    }

    private TutoringOfferResponse toResponse(TutoringOffer offer) {
        return new TutoringOfferResponse(
                offer.getId(),
                offer.getTitle(),
                offer.getDescription(),
                new LinkedHashSet<>(offer.getTopicTags()),
                offer.getOwner().getId()
        );
    }
}
