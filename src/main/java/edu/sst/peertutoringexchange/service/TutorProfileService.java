package edu.sst.peertutoringexchange.service;

import edu.sst.peertutoringexchange.dto.*;
import edu.sst.peertutoringexchange.entity.TutorProfile;
import edu.sst.peertutoringexchange.repository.TutorProfileRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import static org.springframework.http.HttpStatus.*;

@Service
@Transactional
public class TutorProfileService {
    private final TutorProfileRepository profiles;

    public TutorProfileService(TutorProfileRepository profiles) {
        this.profiles = profiles;
    }

    public TutorProfileResponse create(TutorProfileCreateRequest request) {
        TutorProfile profile = new TutorProfile();
        profile.setName(request.name().strip());
        profile.setEmail(checkEmail(request.email(), null));
        profile.setBio(request.bio().strip());
        profile.setTags(Tags.cleanAll(request.tags()));
        return toResponse(profiles.save(profile));
    }

    public List<TutorProfileResponse> findAll() {
        return profiles.findAll().stream().map(this::toResponse).toList();
    }

    public TutorProfileResponse findById(Long id) {
        return toResponse(getProfile(id));
    }

    public TutorProfileResponse replace(Long id, TutorProfileReplaceRequest request) {
        TutorProfile profile = getProfile(id);
        profile.setName(request.name().strip());
        profile.setEmail(checkEmail(request.email(), id));
        profile.setBio(request.bio().strip());
        profile.setTags(Tags.cleanAll(request.tags()));
        return toResponse(profiles.save(profile));
    }

    public TutorProfileResponse patch(Long id, TutorProfilePatchRequest request) {
        TutorProfile profile = getProfile(id);
        if (request.name() != null) profile.setName(request.name().strip());
        if (request.email() != null) profile.setEmail(checkEmail(request.email(), id));
        if (request.bio() != null) profile.setBio(request.bio().strip());
        if (request.tags() != null) profile.setTags(Tags.cleanAll(request.tags()));
        return toResponse(profiles.save(profile));
    }

    public List<TutorProfileResponse> searchByTag(String tag) {
        return profiles.findDistinctByTag(Tags.clean(tag)).stream().map(this::toResponse).toList();
    }

    private TutorProfile getProfile(Long id) {
        return profiles.findById(id)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Tutor not found"));
    }

    private String checkEmail(String input, Long currentId) {
        String email = input.strip().toLowerCase(Locale.ROOT);
        Optional<TutorProfile> match = profiles.findByEmailIgnoreCase(email);
        // A tutor can keep their own email when editing their profile.
        if (match.isPresent() && !match.get().getId().equals(currentId)) {
            throw new ResponseStatusException(CONFLICT, "Email already in use");
        }
        return email;
    }

    private TutorProfileResponse toResponse(TutorProfile profile) {
        return new TutorProfileResponse(profile.getId(), profile.getName(), profile.getEmail(),
                profile.getBio(), new LinkedHashSet<>(profile.getTags()));
    }
}
