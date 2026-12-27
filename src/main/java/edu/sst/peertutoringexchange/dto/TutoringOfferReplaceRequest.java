package edu.sst.peertutoringexchange.dto;

import jakarta.validation.constraints.*;
import java.util.Set;

public record TutoringOfferReplaceRequest(
        @NotBlank @Size(max = 120) String title,
        @NotBlank @Size(max = 600) String description,
        @NotNull @Positive Long ownerId,
        @NotNull @Size(min = 1, max = 10) Set<@NotBlank @Size(max = 40) String> tags
) {}
