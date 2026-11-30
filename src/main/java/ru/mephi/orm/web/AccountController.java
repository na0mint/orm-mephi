package ru.mephi.orm.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import ru.mephi.orm.dto.Accounts;
import ru.mephi.orm.service.AccountService;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class AccountController {
    private final AccountService accounts;

    @GetMapping("/csrf")
    public CsrfToken csrf(CsrfToken token) {
        return token;
    }

    @PostMapping("/users")
    @ResponseStatus(HttpStatus.CREATED)
    public Accounts.Summary register(@Valid @RequestBody Accounts.Register input) {
        return accounts.register(input);
    }

    @PostMapping("/admin/users")
    @ResponseStatus(HttpStatus.CREATED)
    public Accounts.Summary create(@Valid @RequestBody Accounts.AdminRegister input) {
        return accounts.createAsAdmin(input);
    }

    @GetMapping("/users")
    public List<Accounts.Summary> users() {
        return accounts.list();
    }

    @GetMapping("/users/me")
    public Accounts.Summary me() {
        return accounts.me();
    }

    @GetMapping("/users/{id}")
    public Accounts.Summary user(@PathVariable @Positive long id) {
        return accounts.get(id);
    }

    @PutMapping("/users/{id}")
    public Accounts.Summary rename(@PathVariable @Positive long id, @Valid @RequestBody Accounts.Rename input) {
        return accounts.rename(id, input);
    }

    @DeleteMapping("/users/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable @Positive long id) {
        accounts.delete(id);
    }

    @GetMapping("/users/{id}/profile")
    public Accounts.ProfileView profile(@PathVariable @Positive long id) {
        return accounts.profile(id);
    }

    @PutMapping("/users/{id}/profile")
    public Accounts.ProfileView profile(@PathVariable @Positive long id, @Valid @RequestBody Accounts.ProfileInput input) {
        return accounts.saveProfile(id, input);
    }

    @DeleteMapping("/users/{id}/profile")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteProfile(@PathVariable @Positive long id) {
        accounts.deleteProfile(id);
    }
}
