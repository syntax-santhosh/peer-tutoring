package edu.sst.peertutoringexchange.service;

import edu.sst.peertutoringexchange.dto.TutoringOfferCreateRequest;
import edu.sst.peertutoringexchange.dto.TutoringOfferPatchRequest;
import edu.sst.peertutoringexchange.dto.TutoringOfferReplaceRequest;
import edu.sst.peertutoringexchange.dto.TutoringOfferResponse;
import edu.sst.peertutoringexchange.entity.TutorProfile;
import edu.sst.peertutoringexchange.entity.TutoringOffer;
import edu.sst.peertutoringexchange.repository.TutorProfileRepository;
import edu.sst.peertutoringexchange.repository.TutoringOfferRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class TutoringOfferService {

    private final TutoringOfferRepository tutoringOfferRepository;
    private final TutorProfileRepository tutorProfileRepository;

    public TutoringOfferService(TutoringOfferRepository tutoringOfferRepository,
                                TutorProfileRepository tutorProfileRepository) {
        this.tutoringOfferRepository = tutoringOfferRepository;
        this.tutorProfileRepository = tutorProfileRepository;
    }

    @Transactional
    public TutoringOfferResponse create(TutoringOfferCreateRequest request) {
        TutorProfile owner = findOwnerOrThrow(request.getOwnerId());

        TutoringOffer offer = new TutoringOffer(
                request.getTitle().trim(),
                request.getDescription().trim(),
                normalizeTags(request.getTags()),
                owner
        );

        TutoringOffer saved = tutoringOfferRepository.save(offer);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<TutoringOfferResponse> findAll() {
        return tutoringOfferRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public TutoringOfferResponse findById(Long id) {
        return toResponse(getEntityById(id));
    }

    @Transactional
    public TutoringOfferResponse replace(Long id, TutoringOfferReplaceRequest request) {
        TutoringOffer existing = getEntityById(id);
        TutorProfile owner = findOwnerOrThrow(request.getOwnerId());

        existing.setTitle(request.getTitle().trim());
        existing.setDescription(request.getDescription().trim());
        existing.setTags(normalizeTags(request.getTags()));
        existing.setOwner(owner);

        TutoringOffer saved = tutoringOfferRepository.save(existing);
        return toResponse(saved);
    }

    @Transactional
    public TutoringOfferResponse patch(Long id, TutoringOfferPatchRequest request) {
        TutoringOffer existing = getEntityById(id);

        if (request.getTitle() != null) {
            if (request.getTitle().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Title must not be blank");
            }
            existing.setTitle(request.getTitle().trim());
        }

        if (request.getDescription() != null) {
            if (request.getDescription().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Description must not be blank");
            }
            existing.setDescription(request.getDescription().trim());
        }

        if (request.getTags() != null) {
            Set<String> normalizedTags = normalizeTags(request.getTags());
            if (normalizedTags.isEmpty()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "At least one non-blank topic tag is required");
            }
            existing.setTags(normalizedTags);
        }

        if (request.getOwnerId() != null) {
            existing.setOwner(findOwnerOrThrow(request.getOwnerId()));
        }

        TutoringOffer saved = tutoringOfferRepository.save(existing);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<TutoringOfferResponse> searchByTag(String tag) {
        if (tag == null || tag.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Query parameter 'tag' must not be blank");
        }
        return tutoringOfferRepository.findDistinctByTag(tag.trim()).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TutoringOfferResponse> findByOwnerId(Long ownerId) {
        findOwnerOrThrow(ownerId);
        return tutoringOfferRepository.findByOwner_Id(ownerId).stream()
                .map(this::toResponse)
                .toList();
    }

    private TutoringOffer getEntityById(Long id) {
        return tutoringOfferRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Tutoring offer not found with id: " + id
                ));
    }

    private TutorProfile findOwnerOrThrow(Long ownerId) {
        return tutorProfileRepository.findById(ownerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Tutor profile (owner) not found with id: " + ownerId
                ));
    }

    private Set<String> normalizeTags(Set<String> rawTags) {
        Set<String> normalized = new LinkedHashSet<>();
        for (String tag : rawTags) {
            if (tag == null || tag.isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tag must not be blank");
            }
            normalized.add(tag.trim().toLowerCase(Locale.ROOT));
        }
        return normalized;
    }

    private TutoringOfferResponse toResponse(TutoringOffer offer) {
        return new TutoringOfferResponse(
                offer.getId(),
                offer.getTitle(),
                offer.getDescription(),
                new LinkedHashSet<>(offer.getTags()),
                offer.getOwner().getId()
        );
    }
}
