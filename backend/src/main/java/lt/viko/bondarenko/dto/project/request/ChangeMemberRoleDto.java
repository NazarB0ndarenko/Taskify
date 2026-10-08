package lt.viko.bondarenko.dto.project.request;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lt.viko.bondarenko.entity.ProjectMember;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ChangeMemberRoleDto {

    /** MANAGER or USER; ownership cannot be transferred. */
    @NotNull(message = "Choose a role")
    private ProjectMember.Role role;
}
