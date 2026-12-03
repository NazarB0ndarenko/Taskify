package lt.viko.bondarenko.mappper;

import lt.viko.bondarenko.dto.task.response.MemberTaskAssignmentDto;
import lt.viko.bondarenko.dto.task.response.TaskDiscussionMessageDto;
import lt.viko.bondarenko.dto.task.response.TaskDto;
import lt.viko.bondarenko.dto.task.response.TaskLabelDto;
import lt.viko.bondarenko.dto.task.response.TaskWithAssigneesDto;
import lt.viko.bondarenko.dto.task.response.TaskWithLabelsDto;
import lt.viko.bondarenko.dto.user.response.UserShortDto;
import lt.viko.bondarenko.entity.MemberTaskAssignment;
import lt.viko.bondarenko.entity.Task;
import lt.viko.bondarenko.entity.TaskDiscussionMessage;
import lt.viko.bondarenko.entity.TaskLabel;
import lt.viko.bondarenko.entity.User;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.ReportingPolicy;

import java.time.LocalDateTime;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR, imports = LocalDateTime.class)
public interface TaskMapper {

    // ---- Entity -> DTO ----

    @Mapping(target = "projectId", source = "project.id")
    TaskDto toTaskDto(Task task);

    @Mapping(target = "projectId", source = "project.id")
    @Mapping(target = "assignees", source = "memberAssignments")
    TaskWithAssigneesDto toTaskWithAssigneesDto(Task task);

    TaskWithLabelsDto toTaskWithLabelsDto(Task task);

    TaskLabelDto toTaskLabelDto(TaskLabel label);

    @Mapping(target = "memberId", source = "member.id")
    @Mapping(target = "taskId", source = "task.id")
    @Mapping(target = "email", source = "member.user.email")
    @Mapping(target = "firstName", source = "member.user.firstName")
    @Mapping(target = "lastName", source = "member.user.lastName")
    MemberTaskAssignmentDto toMemberTaskAssignmentDto(MemberTaskAssignment assignment);

    @Mapping(target = "taskId", source = "task.id")
    @Mapping(target = "authorId", source = "author.id")
    @Mapping(target = "userInfo", source = "author.user")
    TaskDiscussionMessageDto toTaskDiscussionMessageDto(TaskDiscussionMessage message);

    /** The comment author's info deliberately leaves out the user id (as the API always has). */
    @Mapping(target = "id", ignore = true)
    UserShortDto toCommentAuthorInfo(User user);

    // ---- DTO -> entity ----

    /** Copies the user-editable task fields; id, project and relations are managed by the service. */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "completedAt", ignore = true)
    @Mapping(target = "project", ignore = true)
    @Mapping(target = "memberAssignments", ignore = true)
    @Mapping(target = "labels", ignore = true)
    @Mapping(target = "discussionMessages", ignore = true)
    void updateTaskFromDto(TaskDto dto, @MappingTarget Task task);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "tasks", ignore = true)
    TaskLabel toTaskLabel(TaskLabelDto dto);

    @Mapping(target = "author", ignore = true)
    @Mapping(target = "task", ignore = true)
    @Mapping(target = "postedAt", expression = "java(dto.getPostedAt() != null ? dto.getPostedAt() : LocalDateTime.now())")
    TaskDiscussionMessage toTaskDiscussionMessage(TaskDiscussionMessageDto dto);
}
