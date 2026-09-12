package lt.viko.bondarenko.dto.user.response;

import lt.viko.bondarenko.enums.Role;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserRoleDto {
    private Long id;
    private String email;
    /** Needed by Spring Security internally; never exposed in API responses. */
    @JsonIgnore
    private String password;
    private Role role;
    private boolean emailVerified;
}
