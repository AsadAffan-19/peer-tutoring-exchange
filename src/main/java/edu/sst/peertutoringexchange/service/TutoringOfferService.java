package edu.sst.peertutoringexchange.service;

import edu.sst.peertutoringexchange.dto.*;
import edu.sst.peertutoringexchange.entity.TutorProfile;
import edu.sst.peertutoringexchange.entity.TutoringOffer;
import edu.sst.peertutoringexchange.repository.TutorProfileRepository;
import edu.sst.peertutoringexchange.repository.TutoringOfferRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashSet;
import java.util.List;

import static org.springframework.http.HttpStatus.NOT_FOUND;

@Service
@Transactional
public class TutoringOfferService {
    private final TutoringOfferRepository offers;
    private final TutorProfileRepository profiles;

    public TutoringOfferService(TutoringOfferRepository offers, TutorProfileRepository profiles) {
        this.offers = offers;
        this.profiles = profiles;
    }

    public TutoringOfferResponse create(TutoringOfferCreateRequest request) {
        TutoringOffer offer = new TutoringOffer();
        offer.setTitle(request.title().strip());
        offer.setDescription(request.description().strip());
        offer.setOwner(getOwner(request.ownerId()));
        offer.setTags(Tags.cleanAll(request.tags()));
        return toResponse(offers.save(offer));
    }

    public List<TutoringOfferResponse> findAll() {
        return offers.findAll().stream().map(this::toResponse).toList();
    }

    public TutoringOfferResponse findById(Long id) {
        return toResponse(getOffer(id));
    }

    public TutoringOfferResponse replace(Long id, TutoringOfferReplaceRequest request) {
        TutoringOffer offer = getOffer(id);
        offer.setTitle(request.title().strip());
        offer.setDescription(request.description().strip());
        offer.setOwner(getOwner(request.ownerId()));
        offer.setTags(Tags.cleanAll(request.tags()));
        return toResponse(offers.save(offer));
    }

    public TutoringOfferResponse patch(Long id, TutoringOfferPatchRequest request) {
        TutoringOffer offer = getOffer(id);
        if (request.title() != null) offer.setTitle(request.title().strip());
        if (request.description() != null) offer.setDescription(request.description().strip());
        if (request.ownerId() != null) offer.setOwner(getOwner(request.ownerId()));
        if (request.tags() != null) offer.setTags(Tags.cleanAll(request.tags()));
        return toResponse(offers.save(offer));
    }

    public List<TutoringOfferResponse> searchByTag(String tag) {
        return offers.findDistinctByTag(Tags.clean(tag)).stream().map(this::toResponse).toList();
    }

    public List<TutoringOfferResponse> findByOwnerId(Long ownerId) {
        getOwner(ownerId);
        return offers.findByOwner_Id(ownerId).stream().map(this::toResponse).toList();
    }

    private TutorProfile getOwner(Long id) {
        return profiles.findById(id)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Tutor not found"));
    }

    private TutoringOffer getOffer(Long id) {
        return offers.findById(id)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Offer not found"));
    }

    private TutoringOfferResponse toResponse(TutoringOffer offer) {
        return new TutoringOfferResponse(offer.getId(), offer.getTitle(), offer.getDescription(),
                offer.getOwner().getId(), new LinkedHashSet<>(offer.getTags()));
    }
}
