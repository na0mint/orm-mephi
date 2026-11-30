package ru.mephi.orm.config;

import java.util.List;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import ru.mephi.orm.domain.Role;

public class AccountPrincipal extends User {
    private final Long id;
    private final Role role;

    public AccountPrincipal(ru.mephi.orm.domain.User account) {
        super(account.getEmail(), account.getPasswordHash(),
                List.of(new SimpleGrantedAuthority("ROLE_" + account.getRole())));
        id = account.getId();
        role = account.getRole();
    }

    public Long id() {
        return id;
    }

    public Role role() {
        return role;
    }
}
