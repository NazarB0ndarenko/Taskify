package lt.viko.bondarenko.mappper;

import lt.viko.bondarenko.dto.project.response.LabelStatisticsDto;
import lt.viko.bondarenko.dto.project.response.MemberStatisticsDto;
import lt.viko.bondarenko.entity.ProjectMember;
import lt.viko.bondarenko.entity.TaskLabel;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

/** Maps project members and labels together with the task counts the statistics service computed for them. */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface ProjectStatisticsMapper {

    @Mapping(target = "memberId", source = "member.id")
    @Mapping(target = "email", source = "member.user.email")
    @Mapping(target = "firstName", source = "member.user.firstName")
    @Mapping(target = "lastName", source = "member.user.lastName")
    @Mapping(target = "projectRole", source = "member.projectRole")
    @Mapping(target = "assignedTasks", source = "assignedTasks")
    @Mapping(target = "doneTasks", source = "doneTasks")
    @Mapping(target = "overdueTasks", source = "overdueTasks")
    MemberStatisticsDto toMemberStatisticsDto(ProjectMember member, long assignedTasks, long doneTasks,
            long overdueTasks);

    @Mapping(target = "labelId", source = "label.id")
    @Mapping(target = "title", source = "label.title")
    @Mapping(target = "color", source = "label.color")
    @Mapping(target = "totalTasks", source = "totalTasks")
    @Mapping(target = "doneTasks", source = "doneTasks")
    LabelStatisticsDto toLabelStatisticsDto(TaskLabel label, long totalTasks, long doneTasks);
}
