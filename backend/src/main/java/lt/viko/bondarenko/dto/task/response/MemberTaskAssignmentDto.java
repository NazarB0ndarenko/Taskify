package lt.viko.bondarenko.dto.task.response;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class MemberTaskAssignmentDto {
    private Long id;
    private Long memberId;
    private Long taskId;
    private LocalDateTime assignedOn;
    private String email;
    private String firstName;
    private String lastName;
}
