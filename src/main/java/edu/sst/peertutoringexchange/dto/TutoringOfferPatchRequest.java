package edu.sst.peertutoringexchange.dto;

import jakarta.validation.constraints.*;
import java.util.Set;

public record TutoringOfferPatchRequest(
        @Pattern(regexp = "(?s).*\\S.*") @Size(max = 120) String title,
        @Pattern(regexp = "(?s).*\\S.*") @Size(max = 600) String description,
        @Positive Long ownerId,
        @Size(min = 1, max = 10) Set<@NotBlank @Size(max = 40) String> tags
) {}
