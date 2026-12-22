package edu.sst.peertutoringexchange.service;

import edu.sst.peertutoringexchange.dto.TutorProfileCreateRequest;
import edu.sst.peertutoringexchange.dto.TutorProfilePatchRequest;
import edu.sst.peertutoringexchange.dto.TutorProfileReplaceRequest;
import edu.sst.peertutoringexchange.dto.TutorProfileResponse;
import edu.sst.peertutoringexchange.entity.TutorProfile;
import edu.sst.peertutoringexchange.repository.TutorProfileRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

@Service
public class TutorProfileService {

    private final TutorProfileRepository tutorProfileRepository;

    public TutorProfileService(TutorProfileRepository tutorProfileRepository) {
        this.tutorProfileRepository = tutorProfileRepository;
    }

    @Transactional
    public TutorProfileResponse create(TutorProfileCreateRequest request) {
        String normalizedEmail = request.getEmail().trim().toLowerCase(Locale.ROOT);
        ensureEmailAvailable(normalizedEmail, null);

        TutorProfile profile = new TutorProfile(
                request.getName().trim(),
                normalizedEmail,
                request.getBio().trim(),
                normalizeTags(request.getTags())
        );

        TutorProfile saved = tutorProfileRepository.save(profile);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<TutorProfileResponse> findAll() {
        return tutorProfileRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public TutorProfileResponse findById(Long id) {
        return toResponse(getEntityById(id));
    }

    @Transactional
    public TutorProfileResponse replace(Long id, TutorProfileReplaceRequest request) {
        TutorProfile existing = getEntityById(id);
        String normalizedEmail = request.getEmail().trim().toLowerCase(Locale.ROOT);
        ensureEmailAvailable(normalizedEmail, existing.getId());

        existing.setName(request.getName().trim());
        existing.setEmail(normalizedEmail);
        existing.setBio(request.getBio().trim());
        existing.setTags(normalizeTags(request.getTags()));

        TutorProfile saved = tutorProfileRepository.save(existing);
        return toResponse(saved);
    }

    @Transactional
    public TutorProfileResponse patch(Long id, TutorProfilePatchRequest request) {
        TutorProfile existing = getEntityById(id);

        if (request.getName() != null) {
            if (request.getName().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Name must not be blank");
            }
            existing.setName(request.getName().trim());
        }

        if (request.getEmail() != null) {
            if (request.getEmail().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Email must not be blank");
            }
            String normalizedEmail = request.getEmail().trim().toLowerCase(Locale.ROOT);
            ensureEmailAvailable(normalizedEmail, existing.getId());
            existing.setEmail(normalizedEmail);
        }

        if (request.getBio() != null) {
            if (request.getBio().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Bio must not be blank");
            }
            existing.setBio(request.getBio().trim());
        }

        if (request.getTags() != null) {
            Set<String> normalizedTags = normalizeTags(request.getTags());
            if (normalizedTags.isEmpty()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "At least one non-blank subject tag is required");
            }
            existing.setTags(normalizedTags);
        }

        TutorProfile saved = tutorProfileRepository.save(existing);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<TutorProfileResponse> searchByTag(String tag) {
        if (tag == null || tag.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Query parameter 'tag' must not be blank");
        }
        return tutorProfileRepository.findDistinctByTag(tag.trim()).stream()
                .map(this::toResponse)
                .toList();
    }

    TutorProfile getEntityById(Long id) {
        return tutorProfileRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Tutor profile not found with id: " + id
                ));
    }

    private void ensureEmailAvailable(String email, Long excludeId) {
        Optional<TutorProfile> existing = tutorProfileRepository.findByEmailIgnoreCase(email);
        if (existing.isPresent() && !existing.get().getId().equals(excludeId)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Contact email is already in use: " + email
            );
        }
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

    private TutorProfileResponse toResponse(TutorProfile profile) {
        return new TutorProfileResponse(
                profile.getId(),
                profile.getName(),
                profile.getEmail(),
                profile.getBio(),
                new LinkedHashSet<>(profile.getTags())
        );
    }
}
