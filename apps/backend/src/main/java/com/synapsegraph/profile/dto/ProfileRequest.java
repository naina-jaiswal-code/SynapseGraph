package com.synapsegraph.profile.dto;

import jakarta.validation.constraints.Size;

public record ProfileRequest(
        @Size(max = 200, message = "Title must not exceed 200 characters")
        String title,

        @Size(max = 2000, message = "Bio must not exceed 2000 characters")
        String bio,

        @Size(max = 100, message = "Location must not exceed 100 characters")
        String location,

        @Size(max = 50, message = "Timezone must not exceed 50 characters")
        String timezone,

        String avatarUrl,
        String linkedinUrl,
        String githubUsername
) {
}
