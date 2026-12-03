package lt.viko.bondarenko.service.serviceimpl;

import lt.viko.bondarenko.dto.project.request.InvitationDto;
import lt.viko.bondarenko.entity.Project;
import lt.viko.bondarenko.entity.ProjectConfiguration;
import lt.viko.bondarenko.entity.ProjectInteraction;
import lt.viko.bondarenko.entity.ProjectMember;
import lt.viko.bondarenko.entity.User;
import lt.viko.bondarenko.exception.ForbiddenException;
import lt.viko.bondarenko.exception.MaxParticipantsReachedException;
import lt.viko.bondarenko.dto.project.response.PublicProjectDto;
import lt.viko.bondarenko.mappper.ProjectMapper;
import lt.viko.bondarenko.mappper.ProjectMapperImpl;
import lt.viko.bondarenko.mappper.UserMapperImpl;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import lt.viko.bondarenko.repository.ProjectInteractionRepository;
import lt.viko.bondarenko.repository.ProjectMemberRepository;
import lt.viko.bondarenko.repository.ProjectRepository;
import lt.viko.bondarenko.service.NotificationService;
import lt.viko.bondarenko.service.UserService;
import lt.viko.bondarenko.exception.AlreadyExistsException;
import lt.viko.bondarenko.exception.MailServiceException;
import lt.viko.bondarenko.repository.UserRepository;
import lt.viko.bondarenko.service.MailSendingService;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.test.util.ReflectionTestUtils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProjectServiceImplTest {

    // Deliberately above 127: Long values outside the Integer cache are distinct objects,
    // which used to break the "is this my invitation?" check.
    private static final long USER_ID = 1000L;
    private static final long PROJECT_ID = 20L;
    private static final long INTERACTION_ID = 5L;

    @Mock
    private ProjectRepository projectRepo;
    @Mock
    private ProjectMemberRepository projectMemberRepo;
    @Mock
    private ProjectInteractionRepository interactionRepo;
    @Mock
    private NotificationService notificationService;
    @Mock
    private UserService userService;
    @Mock
    private UserRepository userRepository;
    @Mock
    private MailSendingService mailSendingService;
    @Mock
    private lt.viko.bondarenko.service.ProjectStatisticsService projectStatisticsService;
    @Spy
    private ProjectMapper projectMapper = new ProjectMapperImpl(new UserMapperImpl());

    @InjectMocks
    private ProjectServiceImpl projectService;

    private User invitee;
    private User owner;
    private Project project;

    @BeforeEach
    void setUp() {
        invitee = User.builder().id(Long.valueOf(USER_ID)).email("invitee@example.com").build();
        owner = User.builder().id(2L).email("owner@example.com").build();
        project = Project.builder().id(PROJECT_ID).title("Demo").build();
        project.setConfig(ProjectConfiguration.builder().maxParticipants(10).isPublic(true).build());
        ReflectionTestUtils.setField(projectService, "frontendUrl", "http://localhost:3000");
    }

    private ProjectInteraction pendingInvitationFor(User user) {
        return ProjectInteraction.builder()
                .id(INTERACTION_ID)
                .user(user)
                .project(project)
                .type(ProjectInteraction.Type.INVITATION)
                .status(ProjectInteraction.Status.PENDING)
                .build();
    }

    @Test
    void acceptInvitation_worksForUserIdsOutsideLongCache() {
        // a different Long instance with the same value than the one stored on the invitation
        when(userService.getLoggedInUserId()).thenReturn(new Long(USER_ID));
        ProjectInteraction invitation = pendingInvitationFor(invitee);
        when(interactionRepo.findById(INTERACTION_ID)).thenReturn(Optional.of(invitation));
        when(projectMemberRepo.existsByUserIdAndProjectId(USER_ID, PROJECT_ID)).thenReturn(false);
        when(projectMemberRepo.findByProjectIdAndProjectRole(PROJECT_ID, ProjectMember.Role.OWNER))
                .thenReturn(List.of(ProjectMember.builder().user(owner).build()));

        projectService.acceptInvitation(INTERACTION_ID);

        assertThat(invitation.getStatus()).isEqualTo(ProjectInteraction.Status.ACCEPTED);
        assertThat(invitation.getResponseDate()).isNotNull();

        ArgumentCaptor<ProjectMember> newMember = ArgumentCaptor.forClass(ProjectMember.class);
        verify(projectMemberRepo).save(newMember.capture());
        assertThat(newMember.getValue().getUser()).isEqualTo(invitee);
        assertThat(newMember.getValue().getProjectRole()).isEqualTo(ProjectMember.Role.USER);
        verify(notificationService).createNotification(eq(owner), eq("Invitation accepted"), anyString());
    }

    @Test
    void acceptInvitation_forbiddenForSomeoneElsesInvitation() {
        when(userService.getLoggedInUserId()).thenReturn(USER_ID + 1);
        when(interactionRepo.findById(INTERACTION_ID)).thenReturn(Optional.of(pendingInvitationFor(invitee)));

        assertThatThrownBy(() -> projectService.acceptInvitation(INTERACTION_ID))
                .isInstanceOf(ForbiddenException.class);
        verify(projectMemberRepo, never()).save(any());
    }

    @Test
    void makeProjectInvitation_rejectedWhenProjectIsFull() {
        project.setConfig(ProjectConfiguration.builder().maxParticipants(1).isPublic(true).build());
        project.getMembers().add(ProjectMember.builder().user(owner).build());
        when(userService.getLoggedInUserId()).thenReturn(2L);
        when(projectMemberRepo.existsByUserIdAndProjectIdAndProjectRole(2L, PROJECT_ID, ProjectMember.Role.OWNER))
                .thenReturn(true);
        when(projectRepo.findById(PROJECT_ID)).thenReturn(Optional.of(project));

        InvitationDto dto = new InvitationDto();
        dto.setEmail(invitee.getEmail());

        assertThatThrownBy(() -> projectService.makeProjectInvitation(PROJECT_ID, dto))
                .isInstanceOf(MaxParticipantsReachedException.class);
        verify(interactionRepo, never()).save(any());
    }

    @Test
    void kickMemberOut_cannotKickOwner() {
        ProjectMember ownerMembership = ProjectMember.builder().id(3L).user(owner).project(project)
                .projectRole(ProjectMember.Role.OWNER).build();
        when(projectMemberRepo.findById(3L)).thenReturn(Optional.of(ownerMembership));

        assertThatThrownBy(() -> projectService.kickMemberOut(3L)).isInstanceOf(ForbiddenException.class);
        verify(projectMemberRepo, never()).deleteById(any());
    }

    @Test
    void leaveProject_ownerCannotLeave() {
        when(userService.getLoggedInUserId()).thenReturn(2L);
        when(projectMemberRepo.findByUserIdAndProjectId(2L, PROJECT_ID)).thenReturn(Optional.of(
                ProjectMember.builder().user(owner).project(project).projectRole(ProjectMember.Role.OWNER).build()));

        assertThatThrownBy(() -> projectService.leaveProject(PROJECT_ID)).isInstanceOf(ForbiddenException.class);
        verify(projectMemberRepo, never()).delete(any());
    }

    @Test
    void makeProjectApplication_forbiddenForPrivateProject() {
        when(projectRepo.existsByIdAndConfigIsPublicTrue(PROJECT_ID)).thenReturn(false);

        assertThatThrownBy(() -> projectService.makeProjectApplication(PROJECT_ID))
                .isInstanceOf(ForbiddenException.class);
        verify(interactionRepo, never()).save(any());
    }

    @Test
    void getPublicProjects_loadsMembershipsRequestsAndOwnersOncePerPage() {
        Project memberProject = Project.builder().id(21L).title("Mine").build();
        Project otherProject = Project.builder().id(22L).title("Other").build();
        ProjectMember membership = ProjectMember.builder().id(30L).user(invitee).project(memberProject)
                .projectRole(ProjectMember.Role.USER).build();
        ProjectInteraction pending = ProjectInteraction.builder().user(invitee).project(otherProject)
                .status(ProjectInteraction.Status.PENDING).build();

        when(projectRepo.countAllByConfigIsPublicTrue()).thenReturn(2L);
        when(projectRepo.findAllByConfigIsPublicTrue(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(memberProject, otherProject)));
        when(userService.getLoggedInUserId()).thenReturn(USER_ID);
        when(projectMemberRepo.findByUserIdAndProjectIdIn(USER_ID, List.of(21L, 22L))).thenReturn(List.of(membership));
        when(interactionRepo.findByUserIdAndStatusAndProjectIdIn(USER_ID, ProjectInteraction.Status.PENDING,
                List.of(21L, 22L))).thenReturn(List.of(pending));
        when(projectMemberRepo.findByProjectIdInAndProjectRole(List.of(21L, 22L), ProjectMember.Role.OWNER))
                .thenReturn(List.of(
                        ProjectMember.builder().id(1L).user(owner).project(memberProject).build(),
                        ProjectMember.builder().id(2L).user(owner).project(otherProject).build()));

        Page<PublicProjectDto> page = projectService.getPublicProjects(1, 5, "title", "asc");

        PublicProjectDto mine = page.getContent().get(0);
        PublicProjectDto other = page.getContent().get(1);
        assertThat(mine.isMember()).isTrue();
        assertThat(mine.isHasPendingRequest()).isFalse();
        assertThat(mine.getOwner().getMemberId()).isEqualTo(1L);
        assertThat(other.isMember()).isFalse();
        assertThat(other.isHasPendingRequest()).isTrue();
        assertThat(other.getOwner().getMemberId()).isEqualTo(2L);

        // no per-project lookups
        verify(projectMemberRepo, never()).findByUserIdAndProjectId(anyLong(), anyLong());
        verify(projectMemberRepo, never()).findByProjectIdAndProjectRole(anyLong(), any());
        verify(interactionRepo, never()).existsByUserIdAndProjectIdAndStatus(anyLong(), anyLong(), any());
        verify(projectMemberRepo, times(1)).findByProjectIdInAndProjectRole(any(), any());
    }

    // ---- invitations ----

    private void ownerIsLoggedIn() {
        when(userService.getLoggedInUserId()).thenReturn(2L);
        when(projectMemberRepo.existsByUserIdAndProjectIdAndProjectRole(2L, PROJECT_ID, ProjectMember.Role.OWNER))
                .thenReturn(true);
        when(projectRepo.findById(PROJECT_ID)).thenReturn(Optional.of(project));
    }

    private InvitationDto invitationFor(String email) {
        InvitationDto dto = new InvitationDto();
        dto.setEmail(email);
        return dto;
    }

    @Test
    void makeProjectInvitation_storesItForTheRecipientAndEmailsALinkToIt() {
        owner.setFirstName("Olivia");
        owner.setLastName("Owner");
        invitee.setFirstName("Ivan");
        ownerIsLoggedIn();
        when(userRepository.findUserByEmail(invitee.getEmail())).thenReturn(Optional.of(invitee));
        when(interactionRepo.save(any(ProjectInteraction.class))).thenAnswer(inv -> {
            ProjectInteraction saved = inv.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 55L);
            return saved;
        });
        when(projectMemberRepo.findByProjectIdAndProjectRole(PROJECT_ID, ProjectMember.Role.OWNER))
                .thenReturn(List.of(ProjectMember.builder().user(owner).build()));

        projectService.makeProjectInvitation(PROJECT_ID, invitationFor(invitee.getEmail()));

        ArgumentCaptor<ProjectInteraction> stored = ArgumentCaptor.forClass(ProjectInteraction.class);
        verify(interactionRepo).save(stored.capture());
        assertThat(stored.getValue().getUser()).isEqualTo(invitee);
        assertThat(stored.getValue().getProject()).isEqualTo(project);
        assertThat(stored.getValue().getType()).isEqualTo(ProjectInteraction.Type.INVITATION);
        assertThat(stored.getValue().getStatus()).isEqualTo(ProjectInteraction.Status.PENDING);

        verify(mailSendingService).sendProjectInvitation("invitee@example.com", "Ivan", "Demo", "Olivia Owner",
                "http://localhost:3000/interactions/invitations?invitation=55");
        verify(notificationService).createNotification(eq(invitee), eq("New project invitation"), anyString());
    }

    @Test
    void makeProjectInvitation_survivesAnUnavailableMailServer() {
        ownerIsLoggedIn();
        when(userRepository.findUserByEmail(invitee.getEmail())).thenReturn(Optional.of(invitee));
        when(interactionRepo.save(any(ProjectInteraction.class))).thenAnswer(inv -> inv.getArgument(0));
        when(projectMemberRepo.findByProjectIdAndProjectRole(PROJECT_ID, ProjectMember.Role.OWNER))
                .thenReturn(List.of(ProjectMember.builder().user(owner).build()));
        org.mockito.Mockito.doThrow(new MailServiceException("smtp down")).when(mailSendingService)
                .sendProjectInvitation(any(), any(), any(), any(), any());

        assertThat(projectService.makeProjectInvitation(PROJECT_ID, invitationFor(invitee.getEmail())).getMessage())
                .isEqualTo("Project invitation has been succesfully sent.");
        verify(interactionRepo).save(any(ProjectInteraction.class));
    }

    @Test
    void makeProjectInvitation_isOwnerOnly() {
        when(userService.getLoggedInUserId()).thenReturn(3L);
        when(projectMemberRepo.existsByUserIdAndProjectIdAndProjectRole(3L, PROJECT_ID, ProjectMember.Role.OWNER))
                .thenReturn(false);

        assertThatThrownBy(() -> projectService.makeProjectInvitation(PROJECT_ID, invitationFor("x@x.lt")))
                .isInstanceOf(ForbiddenException.class);
        verify(interactionRepo, never()).save(any());
        verify(mailSendingService, never()).sendProjectInvitation(any(), any(), any(), any(), any());
    }

    @Test
    void makeProjectInvitation_rejectsDuplicatesAndExistingMembers() {
        ownerIsLoggedIn();
        when(userRepository.findUserByEmail(invitee.getEmail())).thenReturn(Optional.of(invitee));
        when(interactionRepo.existsByUserIdAndProjectIdAndStatus(USER_ID, PROJECT_ID,
                ProjectInteraction.Status.PENDING)).thenReturn(true);

        assertThatThrownBy(() -> projectService.makeProjectInvitation(PROJECT_ID, invitationFor(invitee.getEmail())))
                .isInstanceOf(AlreadyExistsException.class);

        when(projectMemberRepo.existsByUserIdAndProjectId(USER_ID, PROJECT_ID)).thenReturn(true);
        assertThatThrownBy(() -> projectService.makeProjectInvitation(PROJECT_ID, invitationFor(invitee.getEmail())))
                .isInstanceOf(lt.viko.bondarenko.exception.UserAlreadyMemberException.class);
        verify(mailSendingService, never()).sendProjectInvitation(any(), any(), any(), any(), any());
    }

    @Test
    void acceptInvitation_isRejectedWhenTheProjectFilledUpMeanwhile() {
        project.setConfig(ProjectConfiguration.builder().maxParticipants(1).isPublic(true).build());
        project.getMembers().add(ProjectMember.builder().user(owner).build());
        when(userService.getLoggedInUserId()).thenReturn(USER_ID);
        when(interactionRepo.findById(INTERACTION_ID)).thenReturn(Optional.of(pendingInvitationFor(invitee)));

        assertThatThrownBy(() -> projectService.acceptInvitation(INTERACTION_ID))
                .isInstanceOf(MaxParticipantsReachedException.class);
        verify(projectMemberRepo, never()).save(any());
    }

    @Test
    void makeProjectInvitation_emailsOnlyAfterTheTransactionCommitted() {
        ownerIsLoggedIn();
        when(userRepository.findUserByEmail(invitee.getEmail())).thenReturn(Optional.of(invitee));
        when(interactionRepo.save(any(ProjectInteraction.class))).thenAnswer(inv -> inv.getArgument(0));
        when(projectMemberRepo.findByProjectIdAndProjectRole(PROJECT_ID, ProjectMember.Role.OWNER))
                .thenReturn(List.of(ProjectMember.builder().user(owner).build()));

        org.springframework.transaction.support.TransactionSynchronizationManager.initSynchronization();
        try {
            projectService.makeProjectInvitation(PROJECT_ID, invitationFor(invitee.getEmail()));
            verify(mailSendingService, never()).sendProjectInvitation(any(), any(), any(), any(), any());

            org.springframework.transaction.support.TransactionSynchronizationManager.getSynchronizations()
                    .forEach(org.springframework.transaction.support.TransactionSynchronization::afterCommit);
            verify(mailSendingService).sendProjectInvitation(eq("invitee@example.com"), any(), eq("Demo"), any(),
                    any());
        } finally {
            org.springframework.transaction.support.TransactionSynchronizationManager.clearSynchronization();
        }
    }

    // ---- member roles ----

    private ProjectMember memberWithRole(long id, ProjectMember.Role role) {
        return ProjectMember.builder().id(id).project(project).user(invitee).projectRole(role).build();
    }

    @Test
    void changeMemberRole_ownerPromotesAMemberToManagerAndNotifiesThem() {
        ownerIsLoggedIn();
        ProjectMember member = memberWithRole(31L, ProjectMember.Role.USER);
        when(projectMemberRepo.findById(31L)).thenReturn(Optional.of(member));

        String message = projectService.changeMemberRole(PROJECT_ID, 31L, ProjectMember.Role.MANAGER).getMessage();

        assertThat(member.getProjectRole()).isEqualTo(ProjectMember.Role.MANAGER);
        assertThat(message).isEqualTo("The member is now a manager.");
        verify(projectMemberRepo).save(member);
        verify(notificationService).createNotification(eq(invitee), eq("Your project role has changed"), anyString());
        verify(projectStatisticsService).evictStatistics(PROJECT_ID);
    }

    @Test
    void changeMemberRole_ownerTurnsAManagerBackIntoAMember() {
        ownerIsLoggedIn();
        ProjectMember manager = memberWithRole(31L, ProjectMember.Role.MANAGER);
        when(projectMemberRepo.findById(31L)).thenReturn(Optional.of(manager));

        projectService.changeMemberRole(PROJECT_ID, 31L, ProjectMember.Role.USER);

        assertThat(manager.getProjectRole()).isEqualTo(ProjectMember.Role.USER);
    }

    @Test
    void changeMemberRole_isOwnerOnly() {
        when(userService.getLoggedInUserId()).thenReturn(USER_ID);
        when(projectMemberRepo.existsByUserIdAndProjectIdAndProjectRole(USER_ID, PROJECT_ID, ProjectMember.Role.OWNER))
                .thenReturn(false);

        assertThatThrownBy(() -> projectService.changeMemberRole(PROJECT_ID, 31L, ProjectMember.Role.MANAGER))
                .isInstanceOf(ForbiddenException.class);
        verify(projectMemberRepo, never()).save(any());
    }

    @Test
    void changeMemberRole_cannotTransferOwnershipOrDemoteTheOwner() {
        ownerIsLoggedIn();
        assertThatThrownBy(() -> projectService.changeMemberRole(PROJECT_ID, 31L, ProjectMember.Role.OWNER))
                .isInstanceOf(lt.viko.bondarenko.exception.InvalidInputException.class);

        when(projectMemberRepo.findById(1L)).thenReturn(Optional.of(memberWithRole(1L, ProjectMember.Role.OWNER)));
        assertThatThrownBy(() -> projectService.changeMemberRole(PROJECT_ID, 1L, ProjectMember.Role.USER))
                .isInstanceOf(ForbiddenException.class);
        verify(projectMemberRepo, never()).save(any());
    }

    @Test
    void changeMemberRole_rejectsMembersOfOtherProjects() {
        ownerIsLoggedIn();
        ProjectMember foreign = ProjectMember.builder().id(31L).project(Project.builder().id(99L).build())
                .projectRole(ProjectMember.Role.USER).build();
        when(projectMemberRepo.findById(31L)).thenReturn(Optional.of(foreign));

        assertThatThrownBy(() -> projectService.changeMemberRole(PROJECT_ID, 31L, ProjectMember.Role.MANAGER))
                .isInstanceOf(lt.viko.bondarenko.exception.EntityNotFoundException.class);
        assertThat(foreign.getProjectRole()).isEqualTo(ProjectMember.Role.USER);
    }
}
