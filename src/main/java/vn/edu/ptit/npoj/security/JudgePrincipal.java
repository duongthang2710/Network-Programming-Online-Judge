package vn.edu.ptit.npoj.security;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import vn.edu.ptit.npoj.domain.user.UserAccount;
import vn.edu.ptit.npoj.domain.user.UserRole;
import vn.edu.ptit.npoj.domain.user.UserStatus;

public record JudgePrincipal(
        UUID userId,
        String studentCode,
        String passwordHash,
        String displayName,
        UserRole role,
        UserStatus status
) implements UserDetails {

    private static final long serialVersionUID = 1L;

    public static JudgePrincipal from(UserAccount account) {
        return new JudgePrincipal(
                account.id(),
                account.studentCode(),
                account.passwordHash(),
                account.displayName(),
                account.role(),
                account.status()
        );
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    @Override
    public String getUsername() {
        return studentCode;
    }

    @Override
    public boolean isEnabled() {
        return status == UserStatus.ACTIVE;
    }
}
