package lt.viko.bondarenko.mappper;

import lt.viko.bondarenko.dto.project.response.ConfigDto;
import lt.viko.bondarenko.dto.project.response.OwnerShortDto;
import lt.viko.bondarenko.dto.project.response.ProjectConfigDto;
import lt.viko.bondarenko.dto.project.response.ProjectInteractionDto;
import lt.viko.bondarenko.dto.project.response.ProjectMemberInfoDto;
import lt.viko.bondarenko.dto.project.response.ProjectShortDto;
import lt.viko.bondarenko.dto.project.response.PublicProjectDto;
import lt.viko.bondarenko.dto.project.response.UserInteractionDto;
import lt.viko.bondarenko.entity.Project;
import lt.viko.bondarenko.entity.ProjectConfiguration;
import lt.viko.bondarenko.entity.ProjectInteraction;
import lt.viko.bondarenko.entity.ProjectMember;
import org.mapstruct.InjectionStrategy;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", uses = UserMapper.class, injectionStrategy = InjectionStrategy.CONSTRUCTOR,
        unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface ProjectMapper {

    /**
     * Maps a project as seen by a particular user.
     *
     * @param owner             the project's owner
     * @param membership        the viewer's membership in the project, or {@code null} if the viewer is not a member
     * @param hasPendingRequest whether the viewer has a pending invitation or application
     */
    @Mapping(target = "id", source = "project.id")
    @Mapping(target = "title", source = "project.title")
    @Mapping(target = "description", source = "project.description")
    @Mapping(target = "createdAt", source = "project.createdAt")
    @Mapping(target = "owner", source = "owner")
    @Mapping(target = "member", expression = "java(membership != null)")
    @Mapping(target = "memberSince", source = "membership.joinDate")
    @Mapping(target = "projectRole", source = "membership.projectRole")
    @Mapping(target = "hasPendingRequest", source = "hasPendingRequest")
    PublicProjectDto toPublicProjectDto(Project project, ProjectMember owner, ProjectMember membership,
            boolean hasPendingRequest);

    @Mapping(target = "userId", source = "user.id")
    @Mapping(target = "memberId", source = "id")
    @Mapping(target = "firstName", source = "user.firstName")
    @Mapping(target = "lastName", source = "user.lastName")
    @Mapping(target = "email", source = "user.email")
    OwnerShortDto toOwnerShortDto(ProjectMember owner);

    @Mapping(target = "userId", source = "user.id")
    @Mapping(target = "projectMemberId", source = "id")
    @Mapping(target = "email", source = "user.email")
    @Mapping(target = "firstName", source = "user.firstName")
    @Mapping(target = "lastName", source = "user.lastName")
    ProjectMemberInfoDto toProjectMemberInfoDto(ProjectMember member);

    ConfigDto toConfigDto(ProjectConfiguration config);

    @Mapping(target = "configId", source = "id")
    @Mapping(target = "projectId", source = "project.id")
    ProjectConfigDto toProjectConfigDto(ProjectConfiguration config);

    ProjectShortDto toProjectShortDto(Project project);

    UserInteractionDto toUserInteractionDto(ProjectInteraction interaction);

    @Mapping(target = "id", source = "interaction.id")
    @Mapping(target = "project", source = "interaction.project")
    @Mapping(target = "owner", source = "owner")
    @Mapping(target = "initAt", source = "interaction.initAt")
    @Mapping(target = "comment", ignore = true)
    ProjectInteractionDto toProjectInteractionDto(ProjectInteraction interaction, ProjectMember owner);
}
