package lt.viko.bondarenko.dto.project.response;

import lt.viko.bondarenko.entity.ProjectMember;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class MemberStatisticsDto {
    private Long memberId;
    private String email;
    private String firstName;
    private String lastName;
    private ProjectMember.Role projectRole;
    private long assignedTasks;
    private long doneTasks;
    private long overdueTasks;
}
