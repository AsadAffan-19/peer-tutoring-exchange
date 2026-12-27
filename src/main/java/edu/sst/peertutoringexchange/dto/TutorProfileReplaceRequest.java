package edu.sst.peertutoringexchange.dto;

import jakarta.validation.constraints.*;
import java.util.Set;

public record TutorProfileReplaceRequest(
        @NotBlank @Size(max = 80) String name,
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Size(max = 600) String bio,
        @NotNull @Size(min = 1, max = 10) Set<@NotBlank @Size(max = 40) String> tags
) {}
