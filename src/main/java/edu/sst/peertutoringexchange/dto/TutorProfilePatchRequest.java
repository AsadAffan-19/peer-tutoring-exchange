package edu.sst.peertutoringexchange.dto;

import jakarta.validation.constraints.*;
import java.util.Set;

public record TutorProfilePatchRequest(
        @Pattern(regexp = "(?s).*\\S.*") @Size(max = 80) String name,
        @Pattern(regexp = "(?s).*\\S.*") @Email @Size(max = 254) String email,
        @Pattern(regexp = "(?s).*\\S.*") @Size(max = 600) String bio,
        @Size(min = 1, max = 10) Set<@NotBlank @Size(max = 40) String> tags
) {}
