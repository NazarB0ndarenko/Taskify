package lt.viko.bondarenko.service.serviceimpl;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import lt.viko.bondarenko.dto.project.request.AcceptProjectDto;
import lt.viko.bondarenko.dto.project.request.InvitationDto;
import lt.viko.bondarenko.dto.common.BasicMessageDto;
import lt.viko.bondarenko.dto.common.BasicNestedResponseDto;
import lt.viko.bondarenko.dto.project.response.ProjectConfigDto;
import lt.viko.bondarenko.dto.project.response.ProjectDto;
import lt.viko.bondarenko.dto.project.response.ProjectInteractionDto;
import lt.viko.bondarenko.dto.project.response.PublicProjectDto;
import lt.viko.bondarenko.dto.project.response.UserInteractionDto;
import lt.viko.bondarenko.dto.project.response.ProjectMemberInfoDto;

import lt.viko.bondarenko.exception.MailServiceException;
import lt.viko.bondarenko.service.MailSendingService;
import lt.viko.bondarenko.service.NotificationService;
import lt.viko.bondarenko.service.ProjectStatisticsService;
import lt.viko.bondarenko.service.ProjectService;
import lt.viko.bondarenko.service.UserService;

import lt.viko.bondarenko.entity.Project;
import lt.viko.bondarenko.entity.ProjectConfiguration;
import lt.viko.bondarenko.entity.ProjectInteraction;
import lt.viko.bondarenko.entity.ProjectMember;
import lt.viko.bondarenko.entity.User;

import lt.viko.bondarenko.exception.AlreadyExistsException;
import lt.viko.bondarenko.exception.EntityNotFoundException;
import lt.viko.bondarenko.exception.ForbiddenException;
import lt.viko.bondarenko.exception.InvalidInputException;
import lt.viko.bondarenko.exception.InvalidInteractionException;
import lt.viko.bondarenko.exception.MaxParticipantsReachedException;
import lt.viko.bondarenko.exception.UserAlreadyMemberException;

import lt.viko.bondarenko.repository.ProjectConfigurationRepository;
import lt.viko.bondarenko.repository.ProjectInteractionRepository;
import lt.viko.bondarenko.repository.ProjectMemberRepository;
import lt.viko.bondarenko.repository.ProjectRepository;
import lt.viko.bondarenko.repository.UserRepository;
import lt.viko.bondarenko.enums.ProjectSortBy;
import lt.viko.bondarenko.mappper.ProjectMapper;
import lt.viko.bondarenko.util.PageableFactory;

import jakarta.transaction.Transactional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.util.UriComponentsBuilder;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProjectServiceImpl implements ProjectService {

    private final ProjectRepository projectRepo;
    private final ProjectMemberRepository projectMemberRepo;
    private final ProjectConfigurationRepository configRepo;
    private final UserRepository userRepository;
    private final ProjectInteractionRepository interactionRepo;
    private final NotificationService notificationService;
    private final UserService userService;
    private final ProjectMapper projectMapper;
    private final MailSendingService mailSendingService;
    private final ProjectStatisticsService projectStatisticsService;

    @Value("${app.frontend.url}")
    private String frontendUrl;

    // ---- Project queries ----

    @Override
    public PublicProjectDto getProjectInfo(Long projectId) {
        Project project = projectRepo.findById(projectId)
                .orElseThrow(() -> new InvalidInputException("project ID", projectId));

        if (isHiddenFromLoggedInUser(project))
            throw new ForbiddenException("You cannot see the private project's information unless you are a member.");

        return toPublicProjectDto(project, null);
    }

    @Override
    public ProjectConfigDto getOwnerProjectInfo(Long projectId) {
        Project project = findProjectAsOwner(projectId);
        return projectMapper.toProjectConfigDto(getProjectConfig(project));
    }

    @Override
    public Page<PublicProjectDto> getPublicProjects(Integer page, Integer size, String sortBy, String sortDirection) {
        if (projectRepo.countAllByConfigIsPublicTrue() == 0)
            return Page.empty();

        Pageable pageable = projectsPageable(page, size, sortBy, sortDirection);
        return toPublicProjectDtos(projectRepo.findAllByConfigIsPublicTrue(pageable));
    }

    @Override
    public Page<PublicProjectDto> getUserProjects(Integer page, Integer size, String sortBy, String sortDirection) {
        Long loggedInUserId = userService.getLoggedInUserId();
        if (projectMemberRepo.countAllByUserId(loggedInUserId) == 0)
            return Page.empty();

        Pageable pageable = projectsPageable(page, size, sortBy, sortDirection);
        return toPublicProjectDtos(projectRepo.findProjectsByUserId(loggedInUserId, pageable));
    }

    @Override
    public Page<ProjectMemberInfoDto> getProjectMembers(Long projectId, Integer page, Integer size,
            String sortDirection) {
        Project project = findProject(projectId);

        if (isHiddenFromLoggedInUser(project))
            throw new ForbiddenException("Only members of the project can perform this action");

        if (projectMemberRepo.countAllByProjectId(projectId) == 0)
            return Page.empty();

        Pageable pageable = PageableFactory.of(page, size, PageableFactory.sort("joinDate", sortDirection));
        return projectMemberRepo.findByProjectId(projectId, pageable).map(projectMapper::toProjectMemberInfoDto);
    }

    // ---- Project management ----

    @Override
    @Transactional
    public BasicNestedResponseDto<ProjectDto> createNewProject(AcceptProjectDto dto) {
        User creator = userService.validateLoggedInUser();

        Project newProject = projectRepo
                .save(Project.builder().title(dto.getTitle()).description(dto.getDescription()).build());

        ProjectConfiguration config = configRepo.save(ProjectConfiguration.builder()
                .project(newProject)
                .isPublic(dto.getIsPublic())
                .maxParticipants(dto.getMaxParticipants())
                .build());

        ProjectMember owner = projectMemberRepo.save(ProjectMember.builder()
                .user(creator)
                .project(newProject)
                .projectRole(ProjectMember.Role.OWNER)
                .build());

        return new BasicNestedResponseDto<>(
                "New project has been successfully created",
                toProjectDto(newProject, owner, config));
    }

    @Override
    @Transactional
    public BasicNestedResponseDto<ProjectDto> updateExistingProject(Long projectId, AcceptProjectDto dto) {
        Project project = findProjectAsOwner(projectId);
        ProjectConfiguration config = getProjectConfig(project);

        project.setTitle(dto.getTitle());
        project.setDescription(dto.getDescription());
        config.setIsPublic(dto.getIsPublic());
        config.setMaxParticipants(dto.getMaxParticipants());

        projectRepo.save(project); // the configuration is saved by cascade

        return new BasicNestedResponseDto<>(
                "Existing project has been succefully updated",
                toProjectDto(project, null, config));
    }

    @Override
    @Transactional
    public BasicMessageDto deleteProject(Long projectId) {
        Project project = findProjectAsOwner(projectId);
        List<User> members = projectMemberRepo.findUsersByProjectId(projectId);
        projectRepo.deleteById(projectId);
        projectStatisticsService.evictStatistics(projectId);

        String message = project.getTitle() + " #" + project.getId() + " has been deleted by its owner.";
        members.forEach(member -> notify(member, "Project has been deleted", message));

        return new BasicMessageDto("Project has been succesfully deleted");
    }

    // ---- Applications and invitations ----

    @Override
    @Transactional
    public BasicMessageDto makeProjectApplication(Long projectId) {
        if (!projectRepo.existsByIdAndConfigIsPublicTrue(projectId))
            throw new ForbiddenException("Users are not allowed to send applications to private projects.");

        Long loggedInUserId = userService.getLoggedInUserId();

        if (projectMemberRepo.existsByUserIdAndProjectId(loggedInUserId, projectId))
            throw new UserAlreadyMemberException("You are already a member of this project.");

        if (hasPendingInteraction(loggedInUserId, projectId))
            throw new AlreadyExistsException("You already have a pending invitiation / application.");

        User applicant = userService.validateLoggedInUser();
        Project project = projectRepo.findById(projectId)
                .orElseThrow(() -> new EntityNotFoundException("No project found with the id of " + projectId));

        interactionRepo.save(newPendingInteraction(applicant, project, ProjectInteraction.Type.APPLICATION));

        notify(getProjectOwner(projectId).getUser(), "New project application",
                applicant.getEmail() + "has applied to join your project " + project.getTitle() + "#" + projectId);

        return new BasicMessageDto("Project application has been succesfully sent.");
    }

    @Override
    @Transactional
    public BasicMessageDto makeProjectInvitation(Long projectId, InvitationDto dto) {
        Project project = findProjectAsOwner(projectId);
        ensureRoomForAnotherMember(project);

        User invitee = userRepository.findUserByEmail(dto.getEmail())
                .orElseThrow(() -> new InvalidInputException("No user exists with the email of " + dto.getEmail()));

        if (projectMemberRepo.existsByUserIdAndProjectId(invitee.getId(), projectId))
            throw new UserAlreadyMemberException("The user is already a member of this project.");

        if (hasPendingInteraction(invitee.getId(), project.getId()))
            throw new AlreadyExistsException("User already has a pending invitiation / application.");

        ProjectInteraction invitation = interactionRepo
                .save(newPendingInteraction(invitee, project, ProjectInteraction.Type.INVITATION));

        notify(invitee, "New project invitation",
                "You have been invited to join project " + project.getTitle() + "#" + projectId);
        User inviter = getProjectOwner(projectId).getUser();
        afterCommit(() -> emailInvitation(invitation, invitee, inviter, project));

        return new BasicMessageDto("Project invitation has been succesfully sent.");
    }

    @Override
    public List<ProjectInteractionDto> getUserInvitations() {
        return pendingInteractionsOfLoggedInUser(ProjectInteraction.Type.INVITATION);
    }

    @Override
    public List<ProjectInteractionDto> getUserApplications() {
        return pendingInteractionsOfLoggedInUser(ProjectInteraction.Type.APPLICATION);
    }

    @Override
    public List<UserInteractionDto> getProjectInvitations(Long projectId) {
        return pendingInteractionsOfProject(projectId, ProjectInteraction.Type.INVITATION);
    }

    @Override
    public List<UserInteractionDto> getProjectApplications(Long projectId) {
        return pendingInteractionsOfProject(projectId, ProjectInteraction.Type.APPLICATION);
    }

    @Override
    @Transactional
    public BasicMessageDto acceptApplication(Long applicationId) {
        ProjectInteraction application = findProjectInteraction(applicationId);
        validateActiveApplication(application);
        Project project = findProjectAsOwner(application.getProject().getId());
        User newMember = application.getUser();

        if (projectMemberRepo.existsByUserIdAndProjectId(newMember.getId(), project.getId()))
            throw new UserAlreadyMemberException();
        ensureRoomForAnotherMember(project);

        respondTo(application, ProjectInteraction.Status.ACCEPTED);
        addRegularMember(newMember, project);
        projectStatisticsService.evictStatistics(project.getId());

        notify(newMember, "Application accepted",
                "Your application to join project " + project.getTitle() + "#" + project.getId()
                        + "has been accepted");

        return new BasicMessageDto("User application to join the project has been accepted");
    }

    @Override
    @Transactional
    public BasicMessageDto declineApplication(Long applicationId) {
        ProjectInteraction application = findProjectInteraction(applicationId);
        validateActiveApplication(application);
        Project project = findProjectAsOwner(application.getProject().getId());

        respondTo(application, ProjectInteraction.Status.DECLINED);

        notify(application.getUser(), "Application declined",
                "Your application to join project " + project.getTitle() + "#" + project.getId()
                        + "has been declined");

        return new BasicMessageDto("User application to join the project has been declined");
    }

    @Override
    @Transactional
    public BasicMessageDto acceptInvitation(Long invitationId) {
        ProjectInteraction invitation = findOwnInvitation(invitationId);
        User user = invitation.getUser();
        Project project = invitation.getProject();

        if (projectMemberRepo.existsByUserIdAndProjectId(user.getId(), project.getId()))
            throw new UserAlreadyMemberException();
        ensureRoomForAnotherMember(project);

        respondTo(invitation, ProjectInteraction.Status.ACCEPTED);
        addRegularMember(user, project);
        projectStatisticsService.evictStatistics(project.getId());

        notify(getProjectOwner(project.getId()).getUser(), "Invitation accepted",
                "User with email of " + user.getEmail() + " has accepted your invitation to join project "
                        + project.getTitle() + "#" + project.getId());

        return new BasicMessageDto("Project invitation has succefully been accepted.");
    }

    @Override
    public BasicMessageDto declineInvitation(Long invitationId) {
        ProjectInteraction invitation = findOwnInvitation(invitationId);
        User user = invitation.getUser();
        Project project = invitation.getProject();

        respondTo(invitation, ProjectInteraction.Status.DECLINED);

        notify(getProjectOwner(project.getId()).getUser(), "Invitation declined",
                "User with email of " + user.getEmail() + " has declined your invitation to join project "
                        + project.getTitle() + "#" + project.getId());

        return new BasicMessageDto("Project invitation has succefully been declined.");
    }

    @Override
    public BasicMessageDto cancelApplication(Long applicationId) {
        Long loggedInUserId = userService.getLoggedInUserId();
        ProjectInteraction application = findProjectInteraction(applicationId);
        validateActiveApplication(application);

        if (!Objects.equals(application.getUser().getId(), loggedInUserId))
            throw new ForbiddenException("Users are not allowed to manage other user's applications");

        interactionRepo.delete(application);
        return new BasicMessageDto("Project application has succefully been canceled.");
    }

    @Override
    public BasicMessageDto cancelInvitation(Long invitationId) {
        ProjectInteraction invitation = findProjectInteraction(invitationId);
        validateThatLoggedInUserIsOwner(invitation.getProject().getId());
        validateActiveInvitation(invitation);

        interactionRepo.delete(invitation);
        return new BasicMessageDto("Project invitation has been succefully canceled.");
    }

    // ---- Membership ----

    @Override
    @Transactional
    public BasicMessageDto kickMemberOut(Long projectMemberId) {
        ProjectMember member = projectMemberRepo.findById(projectMemberId)
                .orElseThrow(() -> new InvalidInputException("project member id", projectMemberId));

        if (member.getProjectRole() == ProjectMember.Role.OWNER)
            throw new ForbiddenException("It is imposiible to kick the owner of the project out.");

        Project project = findProjectAsOwner(member.getProject().getId());
        projectMemberRepo.deleteById(projectMemberId);
        projectStatisticsService.evictStatistics(project.getId());

        notify(member.getUser(), "You have been removed from the project.",
                "The project owner has excluded you from the project " + project.getTitle() + "#" + project.getId());

        return new BasicMessageDto("Project member has been successfully excluded from the project.");
    }

    @Override
    @Transactional
    public BasicMessageDto changeMemberRole(Long projectId, Long projectMemberId, ProjectMember.Role role) {
        Project project = findProjectAsOwner(projectId);
        if (role == null || role == ProjectMember.Role.OWNER)
            throw new InvalidInputException("A member can only be made a manager or a regular member.");

        ProjectMember member = projectMemberRepo.findById(projectMemberId)
                .filter(found -> Objects.equals(found.getProject().getId(), projectId))
                .orElseThrow(() -> new EntityNotFoundException("No member with the id of " + projectMemberId
                        + " in this project"));
        if (member.getProjectRole() == ProjectMember.Role.OWNER)
            throw new ForbiddenException("The owner's role cannot be changed.");

        if (member.getProjectRole() == role)
            return new BasicMessageDto("The member already has this role.");

        member.setProjectRole(role);
        projectMemberRepo.save(member);
        projectStatisticsService.evictStatistics(projectId);

        String newRole = role == ProjectMember.Role.MANAGER ? "manager" : "regular member";
        notify(member.getUser(), "Your project role has changed",
                "You are now a " + newRole + " in project " + project.getTitle() + "#" + project.getId());

        return new BasicMessageDto("The member is now a " + newRole + ".");
    }

    @Override
    @Transactional
    public BasicMessageDto leaveProject(Long projectId) {
        Long loggedInUserId = userService.getLoggedInUserId();
        ProjectMember member = projectMemberRepo.findByUserIdAndProjectId(loggedInUserId, projectId).orElseThrow(
                () -> new InvalidInputException("You are not a part of the project with the id of " + projectId));

        if (member.getProjectRole() == ProjectMember.Role.OWNER)
            throw new ForbiddenException("Owner cannot leave the project. Consider deleting it.");

        projectMemberRepo.delete(member);
        projectStatisticsService.evictStatistics(projectId);

        Project project = member.getProject();
        notify(getProjectOwner(projectId).getUser(), "User has left the project.",
                "The user with the email of " + member.getUser().getEmail() + " has left your project "
                        + project.getTitle() + "#" + project.getId());

        return new BasicMessageDto("You have succesfully left the project.");
    }

    // ---- Lookups and validation ----

    private Project findProject(Long projectId) {
        return projectRepo.findById(projectId).orElseThrow(() -> new EntityNotFoundException("Project", projectId));
    }

    private Project findProjectAsOwner(Long projectId) {
        validateThatLoggedInUserIsOwner(projectId);
        return findProject(projectId);
    }

    private void validateThatLoggedInUserIsOwner(Long projectId) {
        if (!projectMemberRepo.existsByUserIdAndProjectIdAndProjectRole(userService.getLoggedInUserId(), projectId,
                ProjectMember.Role.OWNER))
            throw new ForbiddenException("You are not the owner and cannot perform this action.");
    }

    /** A project is hidden when it is private and the logged-in user is not one of its members. */
    private boolean isHiddenFromLoggedInUser(Project project) {
        return !Boolean.TRUE.equals(getProjectConfig(project).getIsPublic())
                && !projectMemberRepo.existsByUserIdAndProjectId(userService.getLoggedInUserId(), project.getId());
    }

    private ProjectConfiguration getProjectConfig(Project project) {
        ProjectConfiguration config = project.getConfig();
        if (config == null)
            throw new EntityNotFoundException(
                    "Configuraion associated with project with the id of " + project.getId() + " is missing.");
        return config;
    }

    private ProjectMember getProjectOwner(Long projectId) {
        if (projectId == null || projectId <= 0)
            throw new InvalidInputException("project ID", projectId);

        return pickOwner(projectId,
                projectMemberRepo.findByProjectIdAndProjectRole(projectId, ProjectMember.Role.OWNER));
    }

    /** Loads the owners of several projects with one query, keyed by project id. */
    private Map<Long, ProjectMember> getProjectOwners(Collection<Long> projectIds) {
        Map<Long, List<ProjectMember>> ownersByProject = projectMemberRepo
                .findByProjectIdInAndProjectRole(projectIds, ProjectMember.Role.OWNER).stream()
                .collect(Collectors.groupingBy(owner -> owner.getProject().getId()));

        Map<Long, ProjectMember> result = new LinkedHashMap<>();
        for (Long projectId : projectIds)
            result.put(projectId, pickOwner(projectId, ownersByProject.getOrDefault(projectId, List.of())));
        return result;
    }

    private static ProjectMember pickOwner(Long projectId, List<ProjectMember> owners) {
        if (owners.isEmpty())
            throw new EntityNotFoundException("No owner found for the project with the id of " + projectId);
        if (owners.size() > 1)
            log.warn("Multiple owners found for project {}", projectId);
        return owners.get(0);
    }

    private ProjectInteraction findProjectInteraction(Long interactionId) {
        if (interactionId == null || interactionId < 1)
            throw new InvalidInputException("project interaction ID", interactionId);

        return interactionRepo.findById(interactionId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "No project interaction found with the id of " + interactionId));
    }

    /** Finds a pending invitation addressed to the logged-in user. */
    private ProjectInteraction findOwnInvitation(Long invitationId) {
        Long loggedInUserId = userService.getLoggedInUserId();
        ProjectInteraction invitation = findProjectInteraction(invitationId);
        validateActiveInvitation(invitation);

        if (!Objects.equals(invitation.getUser().getId(), loggedInUserId))
            throw new ForbiddenException("Users are not allowed to manage other user's invitations");

        return invitation;
    }

    private void validateActiveInvitation(ProjectInteraction invitation) {
        if (invitation.getType() != ProjectInteraction.Type.INVITATION)
            throw new InvalidInteractionException("This interaction is not an invitation.");
        if (invitation.getStatus() != ProjectInteraction.Status.PENDING)
            throw new InvalidInteractionException("This invitation has already been reviewed.");
    }

    private void validateActiveApplication(ProjectInteraction application) {
        if (application.getType() != ProjectInteraction.Type.APPLICATION)
            throw new InvalidInteractionException("This interaction is not an application.");
        if (application.getStatus() != ProjectInteraction.Status.PENDING)
            throw new InvalidInteractionException("This application has already been reviewew.");
    }

    private boolean hasPendingInteraction(Long userId, Long projectId) {
        return interactionRepo.existsByUserIdAndProjectIdAndStatus(userId, projectId,
                ProjectInteraction.Status.PENDING);
    }

    // ---- Writes ----

    private static ProjectInteraction newPendingInteraction(User user, Project project,
            ProjectInteraction.Type type) {
        return ProjectInteraction.builder()
                .user(user)
                .project(project)
                .type(type)
                .status(ProjectInteraction.Status.PENDING)
                .build();
    }

    private void respondTo(ProjectInteraction interaction, ProjectInteraction.Status status) {
        interaction.setResponseDate(LocalDateTime.now());
        interaction.setStatus(status);
        interactionRepo.save(interaction);
    }

    private void addRegularMember(User user, Project project) {
        projectMemberRepo.save(ProjectMember.builder()
                .user(user)
                .project(project)
                .projectRole(ProjectMember.Role.USER)
                .build());
    }

    /** Several invitations/applications can be pending at once, so the limit is checked again when one is accepted. */
    private void ensureRoomForAnotherMember(Project project) {
        if (project.getMembers().size() >= getProjectConfig(project).getMaxParticipants())
            throw new MaxParticipantsReachedException();
    }

    /**
     * Sends the invitation email. The invitation itself (and the in-app notification) is the source of truth,
     * so a failing mail server only gets logged instead of undoing the invitation.
     */
    private void emailInvitation(ProjectInteraction invitation, User invitee, User inviter, Project project) {
        String invitationUrl = UriComponentsBuilder.fromHttpUrl(frontendUrl)
                .path("/interactions/invitations")
                .queryParam("invitation", invitation.getId())
                .toUriString();
        try {
            mailSendingService.sendProjectInvitation(invitee.getEmail(), displayName(invitee), project.getTitle(),
                    displayName(inviter), invitationUrl);
        } catch (MailServiceException e) {
            log.warn("Invitation {} was created but its email could not be sent", invitation.getId());
        }
    }

    private static String displayName(User user) {
        if (user == null)
            return null;
        String name = ((user.getFirstName() == null ? "" : user.getFirstName()) + " "
                + (user.getLastName() == null ? "" : user.getLastName())).trim();
        return name.isEmpty() ? null : name;
    }

    /** Runs the action once the current transaction has committed (immediately when there is none). */
    private static void afterCommit(Runnable action) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            action.run();
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                action.run();
            }
        });
    }

    private void notify(User recipient, String title, String message) {
        notificationService.createNotification(recipient, title, message);
    }

    // ---- Paging ----

    private Pageable projectsPageable(Integer page, Integer size, String sortBy, String sortDirection) {
        return PageableFactory.of(page, size, PageableFactory.sort(parseProjectSortBy(sortBy).fieldName(),
                sortDirection));
    }

    private static ProjectSortBy parseProjectSortBy(String sortBy) {
        try {
            return ProjectSortBy.valueOf(sortBy.toUpperCase());
        } catch (IllegalArgumentException e) {
            return ProjectSortBy.CREATEDAT;
        }
    }

    // ---- Mapping ----

    private List<ProjectInteractionDto> pendingInteractionsOfLoggedInUser(ProjectInteraction.Type type) {
        List<ProjectInteraction> interactions = interactionRepo.findAllByUserIdAndTypeAndStatus(
                userService.getLoggedInUserId(), type, ProjectInteraction.Status.PENDING);
        if (interactions.isEmpty())
            return List.of();

        Map<Long, ProjectMember> owners = getProjectOwners(
                interactions.stream().map(interaction -> interaction.getProject().getId()).distinct().toList());
        return interactions.stream()
                .map(interaction -> projectMapper.toProjectInteractionDto(interaction,
                        owners.get(interaction.getProject().getId())))
                .toList();
    }

    private List<UserInteractionDto> pendingInteractionsOfProject(Long projectId, ProjectInteraction.Type type) {
        validateThatLoggedInUserIsOwner(projectId);
        return interactionRepo
                .findAllByProjectIdAndTypeAndStatus(projectId, type, ProjectInteraction.Status.PENDING)
                .stream()
                .map(projectMapper::toUserInteractionDto)
                .toList();
    }

    private ProjectDto toProjectDto(Project project, ProjectMember owner, ProjectConfiguration config) {
        return ProjectDto.builder()
                .projectInfo(toPublicProjectDto(project, owner))
                .config(projectMapper.toConfigDto(config))
                .build();
    }

    /**
     * Maps a single project as seen by the logged-in user.
     *
     * @param owner the project owner if already known, otherwise {@code null} to look it up
     */
    private PublicProjectDto toPublicProjectDto(Project project, ProjectMember owner) {
        if (project == null)
            throw new InvalidInputException("Project", null);

        Long loggedInUserId = userService.getLoggedInUserId();
        ProjectMember membership = projectMemberRepo.findByUserIdAndProjectId(loggedInUserId, project.getId())
                .orElse(null);
        boolean hasPendingRequest = membership == null && hasPendingInteraction(loggedInUserId, project.getId());
        ProjectMember projectOwner = owner != null ? owner : getProjectOwner(project.getId());

        return projectMapper.toPublicProjectDto(project, projectOwner, membership, hasPendingRequest);
    }

    /**
     * Maps a page of projects as seen by the logged-in user. Memberships, pending requests and owners are
     * loaded with one query each for the whole page instead of three queries per project.
     */
    private Page<PublicProjectDto> toPublicProjectDtos(Page<Project> projects) {
        if (projects.isEmpty())
            return projects.map(project -> null);

        Long loggedInUserId = userService.getLoggedInUserId();
        List<Long> projectIds = projects.map(Project::getId).getContent();

        Map<Long, ProjectMember> memberships = projectMemberRepo
                .findByUserIdAndProjectIdIn(loggedInUserId, projectIds).stream()
                .collect(Collectors.toMap(member -> member.getProject().getId(), Function.identity(),
                        (first, duplicate) -> first));
        Set<Long> projectsWithPendingRequest = interactionRepo
                .findByUserIdAndStatusAndProjectIdIn(loggedInUserId, ProjectInteraction.Status.PENDING, projectIds)
                .stream()
                .map(interaction -> interaction.getProject().getId())
                .collect(Collectors.toSet());
        Map<Long, ProjectMember> owners = getProjectOwners(projectIds);

        return projects.map(project -> {
            ProjectMember membership = memberships.get(project.getId());
            boolean hasPendingRequest = membership == null && projectsWithPendingRequest.contains(project.getId());
            return projectMapper.toPublicProjectDto(project, owners.get(project.getId()), membership,
                    hasPendingRequest);
        });
    }
}
