package lt.viko.bondarenko.enums;

import org.springframework.security.core.GrantedAuthority;

public enum Role implements GrantedAuthority {
    USER, MODERATOR, ADMIN, DISABLED;

    @Override
    public String getAuthority() {
        return "ROLE_" + name();
    }
}
