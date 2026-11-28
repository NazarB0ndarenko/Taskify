package lt.viko.bondarenko.util;

import lt.viko.bondarenko.dto.user.response.UserRoleDto;
import lt.viko.bondarenko.enums.Role;
import lombok.AllArgsConstructor;
import lombok.Data;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

@Data
@AllArgsConstructor
public class SecurityUser implements UserDetails {

    private UserRoleDto userRoleDto;

    /**
     * Authority granted to accounts with a verified email. It is deliberately not a role: roles describe what
     * a user may do, this only states an account property that most endpoints additionally require.
     */
    public static final String EMAIL_VERIFIED = "EMAIL_VERIFIED";

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        if (userRoleDto.isEmailVerified())
            return List.of(userRoleDto.getRole(), new SimpleGrantedAuthority(EMAIL_VERIFIED));
        return List.of(userRoleDto.getRole());
    }

    @Override
    public String getPassword() {
        return userRoleDto.getPassword();
    }

    @Override
    public String getUsername() {
        return userRoleDto.getEmail();
    }

    /**
     * Banned and disabled accounts carry the {@link Role#DISABLED} role, so password sign-in rejects them with a
     * {@link org.springframework.security.authentication.DisabledException}.
     */
    @Override
    public boolean isEnabled() {
        return userRoleDto.getRole() != Role.DISABLED;
    }

    public Long getId() {
        return userRoleDto.getId();
    }
}

