package ru.mephi.orm.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import ru.mephi.orm.domain.Profile;
import ru.mephi.orm.domain.Role;
import ru.mephi.orm.domain.User;

public final class Accounts {
    private Accounts() {
    }

    public record Register(@NotBlank @Size(max = 140) String name,
                           @NotBlank @Email @Size(max = 254) String email,
                           @NotBlank @Size(min = 12, max = 72) String password) {
    }

    public record AdminRegister(@NotNull @jakarta.validation.Valid Register account, @NotNull Role role) {
    }

    public record Rename(@NotBlank @Size(max = 140) String name) {
    }

    public record Summary(long id, String name, String email, Role role) {
        public static Summary of(User user) {
            return new Summary(user.getId(), user.getName(), user.getEmail(), user.getRole());
        }
    }

    public record ProfileInput(@NotNull @Size(max = 2000) String bio,
                               @Size(max = 500) @Pattern(regexp = "https?://[^\\s]+") String avatarUrl) {
    }

    public record ProfileView(long userId, String bio, String avatarUrl) {
        public static ProfileView of(Profile profile) {
            return new ProfileView(profile.getUser().getId(), profile.getBio(), profile.getAvatarUrl());
        }
    }
}
