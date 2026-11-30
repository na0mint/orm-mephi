package ru.mephi.orm.service;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mephi.orm.domain.Profile;
import ru.mephi.orm.domain.Role;
import ru.mephi.orm.domain.User;
import ru.mephi.orm.dto.Accounts;
import ru.mephi.orm.repository.ProfileRepository;
import ru.mephi.orm.repository.UserRepository;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class AccountService {
    private final UserRepository users;
    private final ProfileRepository profiles;
    private final PasswordEncoder passwords;
    private final Access access;

    @Transactional
    public Accounts.Summary register(Accounts.Register input) {
        return create(input, Role.STUDENT);
    }

    @Transactional
    public Accounts.Summary createAsAdmin(Accounts.AdminRegister input) {
        access.admin();
        return create(input.account(), input.role());
    }

    private Accounts.Summary create(Accounts.Register input, Role role) {
        String email = input.email().strip().toLowerCase(Locale.ROOT);
        if (users.findByEmail(email).isPresent()) {
            throw ApiException.conflict("This email is already registered");
        }
        var user = new User(input.name().strip(), email, role, hashPassword(passwords, input.password()));
        return Accounts.Summary.of(users.save(user));
    }

    public static String hashPassword(PasswordEncoder encoder, String password) {
        if (password.length() < 12 || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw ApiException.invalid("Password must be at least 12 characters and at most 72 UTF-8 bytes");
        }
        return encoder.encode(password);
    }

    public Accounts.Summary get(long id) {
        access.own(id);
        return Accounts.Summary.of(access.user(id));
    }

    public Accounts.Summary me() {
        return get(access.actor().id());
    }

    public List<Accounts.Summary> list() {
        access.admin();
        return users.findAll().stream().map(Accounts.Summary::of).toList();
    }

    @Transactional
    public Accounts.Summary rename(long id, Accounts.Rename input) {
        access.own(id);
        var user = access.user(id);
        user.setName(input.name().strip());
        return Accounts.Summary.of(user);
    }

    @Transactional
    public void delete(long id) {
        access.admin();
        if (access.actor().id() == id) {
            throw ApiException.conflict("An administrator cannot delete their own account");
        }
        users.delete(access.user(id));
    }

    public Accounts.ProfileView profile(long userId) {
        access.own(userId);
        return Accounts.ProfileView.of(findProfile(userId));
    }

    @Transactional
    public Accounts.ProfileView saveProfile(long userId, Accounts.ProfileInput input) {
        access.own(userId);
        var user = access.user(userId);
        var profile = profiles.findByUserId(userId)
                .orElseGet(() -> new Profile(user, input.bio(), input.avatarUrl()));
        profile.setBio(input.bio());
        profile.setAvatarUrl(input.avatarUrl());
        return Accounts.ProfileView.of(profiles.save(profile));
    }

    @Transactional
    public void deleteProfile(long userId) {
        access.own(userId);
        profiles.delete(findProfile(userId));
    }

    private Profile findProfile(long userId) {
        return profiles.findByUserId(userId).orElseThrow(() -> ApiException.missing("Profile for user", userId));
    }
}
