package lt.viko.bondarenko.service;

import lt.viko.bondarenko.entity.ProjectMember;
import java.util.List;

import lt.viko.bondarenko.dto.project.request.AcceptProjectDto;
import lt.viko.bondarenko.dto.project.request.InvitationDto;
import lt.viko.bondarenko.dto.common.BasicMessageDto;
import lt.viko.bondarenko.dto.common.BasicNestedResponseDto;
import lt.viko.bondarenko.dto.project.response.ProjectConfigDto;
import lt.viko.bondarenko.dto.project.response.ProjectDto;
import lt.viko.bondarenko.dto.project.response.ProjectInteractionDto;
import lt.viko.bondarenko.dto.project.response.ProjectMemberInfoDto;
import lt.viko.bondarenko.dto.project.response.PublicProjectDto;
import lt.viko.bondarenko.dto.project.response.UserInteractionDto;
import org.springframework.data.domain.Page;

public interface ProjectService {

    PublicProjectDto getProjectInfo(Long projectId);

    ProjectConfigDto getOwnerProjectInfo(Long projectId);

    Page<PublicProjectDto> getPublicProjects(Integer page, Integer size, String sortBy, String sortDirection);

    Page<PublicProjectDto> getUserProjects(Integer page, Integer size, String sortBy, String sortDirection);

    Page<ProjectMemberInfoDto> getProjectMembers(Long projectId, Integer page, Integer size, String sortDirection);

    BasicNestedResponseDto<ProjectDto> createNewProject(AcceptProjectDto dto);

    BasicNestedResponseDto<ProjectDto> updateExistingProject(Long projectId, AcceptProjectDto dto);

    BasicMessageDto deleteProject(Long projectId);

    BasicMessageDto makeProjectApplication(Long projectId);

    BasicMessageDto makeProjectInvitation(Long projectId, InvitationDto dto);

    BasicMessageDto acceptApplication(Long applicationId);

    BasicMessageDto declineApplication(Long applicationId);

    BasicMessageDto acceptInvitation(Long invitationId);

    BasicMessageDto declineInvitation(Long invitationId);

    BasicMessageDto cancelApplication(Long applicationId);

    BasicMessageDto cancelInvitation(Long invitationId);

    BasicMessageDto kickMemberOut(Long projectMemberId);

    /** Owner only: makes a member a MANAGER or turns a manager back into a regular member (USER). */
    BasicMessageDto changeMemberRole(Long projectId, Long projectMemberId, ProjectMember.Role role);

    BasicMessageDto leaveProject(Long projectId);

    List<ProjectInteractionDto> getUserInvitations();

    List<ProjectInteractionDto> getUserApplications();

    List<UserInteractionDto> getProjectApplications(Long projectId);

    List<UserInteractionDto> getProjectInvitations(Long projectId);
}
