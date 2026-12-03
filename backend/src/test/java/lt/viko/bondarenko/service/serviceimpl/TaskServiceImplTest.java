package lt.viko.bondarenko.service.serviceimpl;

import lt.viko.bondarenko.entity.Project;
import lt.viko.bondarenko.entity.ProjectMember;
import lt.viko.bondarenko.entity.Task;
import lt.viko.bondarenko.enums.TaskStatus;
import lt.viko.bondarenko.exception.AlreadyExistsException;
import lt.viko.bondarenko.exception.ForbiddenException;
import lt.viko.bondarenko.exception.InvalidInputException;
import lt.viko.bondarenko.mappper.TaskMapper;
import lt.viko.bondarenko.mappper.TaskMapperImpl;
import lt.viko.bondarenko.repository.MemberTaskAssignmentRepository;
import lt.viko.bondarenko.repository.ProjectMemberRepository;
import lt.viko.bondarenko.repository.TaskDiscussionMessageRepository;
import lt.viko.bondarenko.repository.TaskRepository;
import lt.viko.bondarenko.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TaskServiceImplTest {

    private static final Long USER_ID = 500L;
    private static final Long PROJECT_ID = 10L;
    private static final Long TASK_ID = 1L;

    @Mock
    private TaskRepository taskRepository;
    @Mock
    private ProjectMemberRepository projectMemberRepository;
    @Mock
    private MemberTaskAssignmentRepository memberTaskAssignmentRepository;
    @Mock
    private UserService userService;
    @Mock
    private TaskDiscussionMessageRepository taskDiscussionMessageRepository;
    @Mock
    private lt.viko.bondarenko.service.NotificationService notificationService;
    @Mock
    private lt.viko.bondarenko.service.ProjectStatisticsService projectStatisticsService;
    @Spy
    private TaskMapper taskMapper = new TaskMapperImpl();

    @InjectMocks
    private TaskServiceImpl taskService;

    private Project project;
    private Task task;

    @BeforeEach
    void setUp() {
        project = Project.builder().id(PROJECT_ID).build();
        task = new Task();
        task.setId(TASK_ID);
        task.setProject(project);
        task.setStatus(TaskStatus.TODO);
    }

    private void loggedInAs(ProjectMember.Role role) {
        when(userService.getLoggedInUserId()).thenReturn(USER_ID);
        when(projectMemberRepository.findByUserIdAndProjectId(USER_ID, PROJECT_ID))
                .thenReturn(Optional.of(ProjectMember.builder().project(project).projectRole(role).build()));
    }

    @ParameterizedTest
    @EnumSource(value = ProjectMember.Role.class, names = { "OWNER", "MANAGER" })
    void updateTaskStatus_allowedForOwnerAndManager(ProjectMember.Role role) {
        when(taskRepository.findById(TASK_ID)).thenReturn(Optional.of(task));
        loggedInAs(role);

        assertThat(taskService.updateTaskStatus(TASK_ID, "in_progress").getStatus())
                .isEqualTo(TaskStatus.IN_PROGRESS);
    }

    @Test
    void updateTaskStatus_forbiddenForRegularMember() {
        when(taskRepository.findById(TASK_ID)).thenReturn(Optional.of(task));
        loggedInAs(ProjectMember.Role.USER);

        assertThatThrownBy(() -> taskService.updateTaskStatus(TASK_ID, "done"))
                .isInstanceOf(ForbiddenException.class)
                .hasMessage(TaskServiceImpl.MODIFY_DENIED_MESSAGE);
        verify(taskRepository, never()).save(any());
    }

    @Test
    void updateTaskStatus_forbiddenForNonMember() {
        when(taskRepository.findById(TASK_ID)).thenReturn(Optional.of(task));
        when(userService.getLoggedInUserId()).thenReturn(USER_ID);
        when(projectMemberRepository.findByUserIdAndProjectId(USER_ID, PROJECT_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> taskService.updateTaskStatus(TASK_ID, "done"))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void commentsAndAssignees_areVisibleToEveryMember() {
        task.setMemberAssignments(new java.util.HashSet<>());
        when(taskRepository.findById(TASK_ID)).thenReturn(Optional.of(task));
        loggedInAs(ProjectMember.Role.USER);
        when(taskDiscussionMessageRepository.findByTaskId(TASK_ID)).thenReturn(java.util.List.of());

        assertThat(taskService.getAllMessagesForTask(TASK_ID)).isEmpty();
        assertThat(taskService.getAllAssigneesForTask(TASK_ID).getAssignees()).isEmpty();
    }

    @Test
    void commentsAndAssignees_stayHiddenFromNonMembers() {
        when(taskRepository.findById(TASK_ID)).thenReturn(Optional.of(task));
        when(userService.getLoggedInUserId()).thenReturn(USER_ID);
        when(projectMemberRepository.findByUserIdAndProjectId(USER_ID, PROJECT_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> taskService.getAllMessagesForTask(TASK_ID)).isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> taskService.getAllAssigneesForTask(TASK_ID)).isInstanceOf(ForbiddenException.class);
    }

    @Test
    void regularMembers_canComment_asThemselves() {
        when(taskRepository.findById(TASK_ID)).thenReturn(Optional.of(task));
        ProjectMember me = ProjectMember.builder().id(21L).project(project).projectRole(ProjectMember.Role.USER)
                .user(lt.viko.bondarenko.entity.User.builder().id(USER_ID).email("me@x.lt").build()).build();
        when(userService.getLoggedInUserId()).thenReturn(USER_ID);
        when(projectMemberRepository.findByUserIdAndProjectId(USER_ID, PROJECT_ID)).thenReturn(Optional.of(me));
        when(taskDiscussionMessageRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        var dto = new lt.viko.bondarenko.dto.task.response.TaskDiscussionMessageDto();
        dto.setMessage("Hello");
        var saved = taskService.addMessageToTask(TASK_ID, dto);

        assertThat(saved.getAuthorId()).isEqualTo(21L);
        assertThat(saved.getMessage()).isEqualTo("Hello");
    }

    @Test
    void getLabelsForTask_allowedForRegularMember() {
        task.setLabels(new java.util.HashSet<>());
        when(taskRepository.findById(TASK_ID)).thenReturn(Optional.of(task));
        loggedInAs(ProjectMember.Role.USER);

        assertThat(taskService.getLabelsForTask(TASK_ID)).isEmpty();
    }

    @Test
    void parseStatus_isCaseInsensitiveAndRejectsUnknownValues() {
        assertThat(TaskServiceImpl.parseStatus("for_review")).isEqualTo(TaskStatus.FOR_REVIEW);
        assertThatThrownBy(() -> TaskServiceImpl.parseStatus("archived")).isInstanceOf(InvalidInputException.class);
        assertThatThrownBy(() -> TaskServiceImpl.parseStatus(null)).isInstanceOf(InvalidInputException.class);
    }

    @Test
    void assignMemberToTask_rejectsMemberOfAnotherProject() {
        when(taskRepository.findById(TASK_ID)).thenReturn(Optional.of(task));
        loggedInAs(ProjectMember.Role.OWNER);
        ProjectMember outsider = ProjectMember.builder().id(7L).project(Project.builder().id(99L).build()).build();
        when(projectMemberRepository.findById(7L)).thenReturn(Optional.of(outsider));

        assertThatThrownBy(() -> taskService.assignMemberToTask(TASK_ID, 7L))
                .isInstanceOf(InvalidInputException.class);
        verify(memberTaskAssignmentRepository, never()).save(any());
    }

    @Test
    void assignMemberToTask_rejectsDuplicateAssignment() {
        when(taskRepository.findById(TASK_ID)).thenReturn(Optional.of(task));
        loggedInAs(ProjectMember.Role.MANAGER);
        ProjectMember member = ProjectMember.builder().id(7L).project(project).build();
        when(projectMemberRepository.findById(7L)).thenReturn(Optional.of(member));
        when(memberTaskAssignmentRepository.existsByTaskAndMember(task, member)).thenReturn(true);

        assertThatThrownBy(() -> taskService.assignMemberToTask(TASK_ID, 7L))
                .isInstanceOf(AlreadyExistsException.class);
        verify(memberTaskAssignmentRepository, never()).save(any());
    }

    // ---- editing ----

    private static lt.viko.bondarenko.dto.task.response.TaskDto edit(String title) {
        return new lt.viko.bondarenko.dto.task.response.TaskDto(99L, title, "New description", TaskStatus.TODO,
                lt.viko.bondarenko.enums.TaskPriority.HIGH, java.time.LocalDateTime.of(2026, 3, 1, 12, 0), 777L, null);
    }

    @Test
    void updateTask_copiesTheEditableFieldsButNotIdOrProject() {
        when(taskRepository.findById(TASK_ID)).thenReturn(Optional.of(task));
        loggedInAs(ProjectMember.Role.MANAGER);

        var result = taskService.updateTask(TASK_ID, edit("New title"));

        assertThat(task.getTitle()).isEqualTo("New title");
        assertThat(task.getDescription()).isEqualTo("New description");
        assertThat(task.getPriority()).isEqualTo(lt.viko.bondarenko.enums.TaskPriority.HIGH);
        assertThat(task.getDeadline()).isEqualTo(java.time.LocalDateTime.of(2026, 3, 1, 12, 0));
        assertThat(task.getId()).isEqualTo(TASK_ID);
        assertThat(task.getProject()).isSameAs(project);
        assertThat(result.getProjectId()).isEqualTo(PROJECT_ID);
        verify(taskRepository).save(task);
    }

    // ---- completion tracking ----

    @Test
    void updateTaskStatus_toDone_stampsCompletedAt() {
        when(taskRepository.findById(TASK_ID)).thenReturn(Optional.of(task));
        loggedInAs(ProjectMember.Role.OWNER);

        java.time.LocalDateTime before = java.time.LocalDateTime.now();
        taskService.updateTaskStatus(TASK_ID, "done");

        assertThat(task.getCompletedAt()).isNotNull().isAfterOrEqualTo(before);
    }

    @Test
    void updateTaskStatus_evictsTheProjectsCachedStatistics() {
        when(taskRepository.findById(TASK_ID)).thenReturn(Optional.of(task));
        loggedInAs(ProjectMember.Role.OWNER);

        taskService.updateTaskStatus(TASK_ID, "done");

        verify(projectStatisticsService).evictStatistics(PROJECT_ID);
    }

    @Test
    void updateTaskStatus_whenForbidden_keepsTheCachedStatistics() {
        when(taskRepository.findById(TASK_ID)).thenReturn(Optional.of(task));
        loggedInAs(ProjectMember.Role.USER);

        assertThatThrownBy(() -> taskService.updateTaskStatus(TASK_ID, "done"))
                .isInstanceOf(ForbiddenException.class);
        verify(projectStatisticsService, never()).evictStatistics(any());
    }

    @Test
    void updateTaskStatus_reopening_clearsCompletedAt() {
        task.setStatus(TaskStatus.DONE);
        task.setCompletedAt(java.time.LocalDateTime.of(2026, 1, 1, 0, 0));
        when(taskRepository.findById(TASK_ID)).thenReturn(Optional.of(task));
        loggedInAs(ProjectMember.Role.MANAGER);

        taskService.updateTaskStatus(TASK_ID, "in_progress");

        assertThat(task.getCompletedAt()).isNull();
    }

    @Test
    void updateTask_onADoneTask_keepsTheOriginalCompletionDate() {
        java.time.LocalDateTime completed = java.time.LocalDateTime.of(2026, 1, 1, 0, 0);
        task.setStatus(TaskStatus.DONE);
        task.setCompletedAt(completed);
        when(taskRepository.findById(TASK_ID)).thenReturn(Optional.of(task));
        loggedInAs(ProjectMember.Role.OWNER);

        var stillDone = edit("Renamed");
        stillDone.setStatus(TaskStatus.DONE);
        taskService.updateTask(TASK_ID, stillDone);

        assertThat(task.getCompletedAt()).isEqualTo(completed);
    }

    @Test
    void recordCompletion_leavesUnknownDatesOfAlreadyDoneTasksUnknown() {
        task.setStatus(TaskStatus.DONE);

        TaskServiceImpl.recordCompletion(task, TaskStatus.DONE);

        assertThat(task.getCompletedAt()).isNull();
    }

    @Test
    void updateTask_rejectsBlankOrTooLongTitles() {
        when(taskRepository.findById(TASK_ID)).thenReturn(Optional.of(task));
        loggedInAs(ProjectMember.Role.OWNER);

        assertThatThrownBy(() -> taskService.updateTask(TASK_ID, edit("   ")))
                .isInstanceOf(InvalidInputException.class).hasMessage("Title cannot be empty");
        assertThatThrownBy(() -> taskService.updateTask(TASK_ID, edit("x".repeat(256))))
                .isInstanceOf(InvalidInputException.class);
        verify(taskRepository, never()).save(any());
    }

    @Test
    void updateTask_forbiddenForRegularMembers() {
        when(taskRepository.findById(TASK_ID)).thenReturn(Optional.of(task));
        loggedInAs(ProjectMember.Role.USER);

        assertThatThrownBy(() -> taskService.updateTask(TASK_ID, edit("Hijacked")))
                .isInstanceOf(ForbiddenException.class);
        assertThat(task.getTitle()).isNull();
    }

    // ---- assignees ----

    @Test
    void assignMemberToTask_allowsSeveralAssignees() {
        when(taskRepository.findById(TASK_ID)).thenReturn(Optional.of(task));
        loggedInAs(ProjectMember.Role.OWNER);
        ProjectMember second = ProjectMember.builder().id(8L).project(project)
                .user(lt.viko.bondarenko.entity.User.builder().id(3L).email("b@x.lt").build()).build();
        when(projectMemberRepository.findById(8L)).thenReturn(Optional.of(second));
        when(memberTaskAssignmentRepository.existsByTaskAndMember(task, second)).thenReturn(false);

        taskService.assignMemberToTask(TASK_ID, 8L);

        verify(memberTaskAssignmentRepository).save(any(lt.viko.bondarenko.entity.MemberTaskAssignment.class));
        verify(notificationService).createNotification(eq(second.getUser()), eq("New task"), any());
    }

    @Test
    void unassignMemberFromTask_removesThatAssignment() {
        when(taskRepository.findById(TASK_ID)).thenReturn(Optional.of(task));
        loggedInAs(ProjectMember.Role.MANAGER);
        ProjectMember member = ProjectMember.builder().id(7L).project(project).build();
        var assignment = new lt.viko.bondarenko.entity.MemberTaskAssignment();
        when(projectMemberRepository.findById(7L)).thenReturn(Optional.of(member));
        when(memberTaskAssignmentRepository.findByTaskAndMember(task, member)).thenReturn(Optional.of(assignment));

        taskService.unassignMemberFromTask(TASK_ID, 7L);

        verify(memberTaskAssignmentRepository).delete(assignment);
    }

    @Test
    void unassignMemberFromTask_failsForAMemberWhoIsNotAssigned() {
        when(taskRepository.findById(TASK_ID)).thenReturn(Optional.of(task));
        loggedInAs(ProjectMember.Role.OWNER);
        ProjectMember member = ProjectMember.builder().id(7L).project(project).build();
        when(projectMemberRepository.findById(7L)).thenReturn(Optional.of(member));
        when(memberTaskAssignmentRepository.findByTaskAndMember(task, member)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> taskService.unassignMemberFromTask(TASK_ID, 7L))
                .isInstanceOf(lt.viko.bondarenko.exception.EntityNotFoundException.class);
        verify(memberTaskAssignmentRepository, never()).delete(any());
    }

    @Test
    void unassignMemberFromTask_forbiddenForRegularMembers() {
        when(taskRepository.findById(TASK_ID)).thenReturn(Optional.of(task));
        loggedInAs(ProjectMember.Role.USER);

        assertThatThrownBy(() -> taskService.unassignMemberFromTask(TASK_ID, 7L))
                .isInstanceOf(ForbiddenException.class);
        verify(memberTaskAssignmentRepository, never()).delete(any());
    }

    // ---- comments ----

    private static lt.viko.bondarenko.entity.TaskDiscussionMessage commentOn(Task commentedTask) {
        var message = new lt.viko.bondarenko.entity.TaskDiscussionMessage();
        message.setId(40L);
        message.setTask(commentedTask);
        return message;
    }

    @Test
    void deleteMessage_allowedForOwnersAndManagersOfTheCommentsProject() {
        when(taskDiscussionMessageRepository.findById(40L)).thenReturn(Optional.of(commentOn(task)));
        loggedInAs(ProjectMember.Role.MANAGER);

        assertThat(taskService.deleteMessage(40L)).isTrue();
        verify(taskDiscussionMessageRepository).deleteById(40L);
    }

    @Test
    void deleteMessage_cannotReachCommentsOfAnotherProjectByChangingTheId() {
        // the logged-in user manages PROJECT_ID, but comment 40 belongs to a task of project 99
        Task otherTask = new Task();
        otherTask.setProject(Project.builder().id(99L).build());
        when(taskDiscussionMessageRepository.findById(40L)).thenReturn(Optional.of(commentOn(otherTask)));
        when(userService.getLoggedInUserId()).thenReturn(USER_ID);
        when(projectMemberRepository.findByUserIdAndProjectId(USER_ID, 99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> taskService.deleteMessage(40L)).isInstanceOf(ForbiddenException.class);
        verify(taskDiscussionMessageRepository, never()).deleteById(any());
    }

    @Test
    void deleteMessage_regularMembersCannotDeleteOtherPeoplesComments() {
        var comment = commentOn(task);
        comment.setAuthor(ProjectMember.builder().id(30L).build());
        when(taskDiscussionMessageRepository.findById(40L)).thenReturn(Optional.of(comment));
        ProjectMember me = ProjectMember.builder().id(21L).project(project).projectRole(ProjectMember.Role.USER).build();
        when(userService.getLoggedInUserId()).thenReturn(USER_ID);
        when(projectMemberRepository.findByUserIdAndProjectId(USER_ID, PROJECT_ID)).thenReturn(Optional.of(me));

        assertThatThrownBy(() -> taskService.deleteMessage(40L))
                .isInstanceOf(ForbiddenException.class)
                .hasMessage(TaskServiceImpl.FOREIGN_COMMENT_MESSAGE);
        verify(taskDiscussionMessageRepository, never()).deleteById(any());
    }

    @Test
    void deleteMessage_authorsCanDeleteTheirOwnComments() {
        var comment = commentOn(task);
        comment.setAuthor(ProjectMember.builder().id(21L).build());
        when(taskDiscussionMessageRepository.findById(40L)).thenReturn(Optional.of(comment));
        ProjectMember me = ProjectMember.builder().id(21L).project(project).projectRole(ProjectMember.Role.USER).build();
        when(userService.getLoggedInUserId()).thenReturn(USER_ID);
        when(projectMemberRepository.findByUserIdAndProjectId(USER_ID, PROJECT_ID)).thenReturn(Optional.of(me));

        assertThat(taskService.deleteMessage(40L)).isTrue();
        verify(taskDiscussionMessageRepository).deleteById(40L);
    }

    @Test
    void board_returnsEachTaskWithItsAssignees() {
        var assignment = new lt.viko.bondarenko.entity.MemberTaskAssignment();
        assignment.setTask(task);
        assignment.setMember(ProjectMember.builder().id(7L)
                .user(lt.viko.bondarenko.entity.User.builder().email("bob@x.lt").firstName("Bob").lastName("Kim").build())
                .build());
        task.setMemberAssignments(new java.util.HashSet<>(java.util.List.of(assignment)));
        when(userService.getLoggedInUserId()).thenReturn(USER_ID);
        when(projectMemberRepository.existsByUserIdAndProjectId(USER_ID, PROJECT_ID)).thenReturn(true);
        when(taskRepository.findByProjectIdAndStatus(PROJECT_ID, TaskStatus.TODO)).thenReturn(java.util.List.of(task));

        var board = taskService.getTasksByProjectAndStatus(PROJECT_ID, "todo");

        assertThat(board).singleElement().satisfies(t -> {
            assertThat(t.getProjectId()).isEqualTo(PROJECT_ID);
            assertThat(t.getAssignees()).singleElement().satisfies(a -> {
                assertThat(a.getMemberId()).isEqualTo(7L);
                assertThat(a.getFirstName()).isEqualTo("Bob");
                assertThat(a.getLastName()).isEqualTo("Kim");
            });
        });
    }
}
