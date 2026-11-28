package lt.viko.bondarenko.util;

import lt.viko.bondarenko.dto.user.response.UserRoleDto;
import lt.viko.bondarenko.enums.Role;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.assertj.core.api.Assertions.assertThat;

class SecurityUserTest {

    private static SecurityUser account(Role role) {
        return new SecurityUser(new UserRoleDto(1L, "ann@x.lt", "hash", role, true));
    }

    @Test
    void disabledAccountIsNotEnabled() {
        SecurityUser user = account(Role.DISABLED);

        assertThat(user.isEnabled()).isFalse();
        assertThat(user.isAccountNonExpired()).isTrue();
        assertThat(user.isAccountNonLocked()).isTrue();
    }

    @ParameterizedTest
    @EnumSource(value = Role.class, names = "DISABLED", mode = EnumSource.Mode.EXCLUDE)
    void otherRolesAreEnabled(Role role) {
        assertThat(account(role).isEnabled()).isTrue();
    }
}
