package lt.viko.bondarenko.service.serviceimpl;

import lt.viko.bondarenko.dto.project.response.ProjectStatisticsDto;
import lt.viko.bondarenko.dto.project.response.WeeklyCompletionDto;
import lt.viko.bondarenko.dto.task.response.TaskWithAssigneesDto;
import lt.viko.bondarenko.entity.MemberTaskAssignment;
import lt.viko.bondarenko.entity.Project;
import lt.viko.bondarenko.entity.ProjectMember;
import lt.viko.bondarenko.entity.Task;
import lt.viko.bondarenko.entity.TaskLabel;
import lt.viko.bondarenko.entity.User;
import lt.viko.bondarenko.enums.TaskPriority;
import lt.viko.bondarenko.enums.TaskStatus;
import lt.viko.bondarenko.exception.EntityNotFoundException;
import lt.viko.bondarenko.exception.ForbiddenException;
import lt.viko.bondarenko.mappper.ProjectStatisticsMapper;
import lt.viko.bondarenko.mappper.ProjectStatisticsMapperImpl;
import lt.viko.bondarenko.mappper.TaskMapper;
import lt.viko.bondarenko.mappper.TaskMapperImpl;
import lt.viko.bondarenko.repository.ProjectMemberRepository;
import lt.viko.bondarenko.repository.ProjectRepository;
import lt.viko.bondarenko.repository.TaskRepository;
import lt.viko.bondarenko.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProjectStatisticsServiceImplTest {

    private static final Long USER_ID = 500L;
    private static final Long PROJECT_ID = 10L;

    @Mock
    private TaskRepository taskRepository;
    @Mock
    private ProjectRepository projectRepository;
    @Mock
    private ProjectMemberRepository projectMemberRepository;
    @Mock
    private UserService userService;
    @Spy
    private TaskMapper taskMapper = new TaskMapperImpl();
    @Spy
    private ProjectStatisticsMapper statisticsMapper = new ProjectStatisticsMapperImpl();

    @InjectMocks
    private ProjectStatisticsServiceImpl statisticsService;

    private final Project project = Project.builder().id(PROJECT_ID).build();
    private final LocalDateTime now = LocalDateTime.now();
    private long nextTaskId = 1;

    private ProjectMember alice;
    private ProjectMember bob;
    private ProjectMember carol;

    @BeforeEach
    void setUp() {
        alice = member(1L, "Alice", ProjectMember.Role.OWNER);
        bob = member(2L, "Bob", ProjectMember.Role.MANAGER);
        carol = member(3L, "Carol", ProjectMember.Role.USER);
    }

    private void loggedInMember() {
        when(projectRepository.existsById(PROJECT_ID)).thenReturn(true);
        when(userService.getLoggedInUserId()).thenReturn(USER_ID);
        when(projectMemberRepository.existsByUserIdAndProjectId(USER_ID, PROJECT_ID)).thenReturn(true);
        when(projectMemberRepository.findByProjectId(eq(PROJECT_ID), any()))
                .thenReturn(new PageImpl<>(List.of(alice, bob, carol)));
    }

    private ProjectMember member(Long id, String name, ProjectMember.Role role) {
        User user = User.builder().id(id * 100).email(name.toLowerCase() + "@x.lt").firstName(name).lastName("L")
                .build();
        return ProjectMember.builder().id(id).user(user).project(project).projectRole(role).build();
    }

    private Task task(TaskStatus status, TaskPriority priority, LocalDateTime deadline, LocalDateTime completedAt,
            ProjectMember... assignees) {
        Task task = new Task();
        task.setId(nextTaskId++);
        task.setTitle("Task " + task.getId());
        task.setProject(project);
        task.setStatus(status);
        task.setPriority(priority);
        task.setDeadline(deadline);
        task.setCompletedAt(completedAt);
        task.setLabels(new HashSet<>());
        for (ProjectMember member : assignees) {
            MemberTaskAssignment assignment = new MemberTaskAssignment();
            assignment.setTask(task);
            assignment.setMember(member);
            task.getMemberAssignments().add(assignment);
        }
        return task;
    }

    private static TaskLabel label(Long id, String title) {
        TaskLabel label = new TaskLabel();
        label.setId(id);
        label.setTitle(title);
        label.setColor("#123456");
        return label;
    }

    @Test
    void getStatistics_summarisesTheProjectsTasks() {
        loggedInMember();
        Task doneThisWeek = task(TaskStatus.DONE, TaskPriority.HIGH, now.minusDays(30), now, alice);
        Task doneLongAgo = task(TaskStatus.DONE, TaskPriority.LOW, null, null, alice, bob);
        Task overdueCritical = task(TaskStatus.IN_PROGRESS, TaskPriority.CRITICAL, now.minusDays(5), null, bob);
        Task overdueOlder = task(TaskStatus.TODO, null, now.minusDays(9), null, bob);
        Task upcoming = task(TaskStatus.FOR_REVIEW, TaskPriority.HIGH, now.plusDays(3), null);
        TaskLabel backend = label(1L, "backend");
        TaskLabel ui = label(2L, "UI");
        doneThisWeek.getLabels().add(backend);
        overdueCritical.getLabels().addAll(Set.of(backend, ui));
        when(taskRepository.findWithAssigneesAndLabelsByProjectId(PROJECT_ID))
                .thenReturn(List.of(doneThisWeek, doneLongAgo, overdueCritical, overdueOlder, upcoming));

        ProjectStatisticsDto stats = statisticsService.getStatistics(PROJECT_ID);

        assertThat(stats.getProjectId()).isEqualTo(PROJECT_ID);
        assertThat(stats.getTotalTasks()).isEqualTo(5);
        assertThat(stats.getDoneTasks()).isEqualTo(2);
        assertThat(stats.getCompletionPercent()).isEqualTo(40);
        assertThat(stats.getOverdueTasks()).isEqualTo(2);
        assertThat(stats.getTasksByStatus()).containsEntry(TaskStatus.TODO, 1L)
                .containsEntry(TaskStatus.IN_PROGRESS, 1L)
                .containsEntry(TaskStatus.FOR_REVIEW, 1L)
                .containsEntry(TaskStatus.DONE, 2L);
        // done tasks are left out; LOW is listed even with no open tasks
        assertThat(stats.getOpenTasksByPriority()).containsExactly(
                java.util.Map.entry("LOW", 0L), java.util.Map.entry("MEDIUM", 0L),
                java.util.Map.entry("HIGH", 1L), java.util.Map.entry("CRITICAL", 1L),
                java.util.Map.entry("NONE", 1L));
        assertThat(stats.getDoneWithoutCompletionDate()).isEqualTo(1);

        assertThat(stats.getMembers()).extracting("firstName", "assignedTasks", "doneTasks", "overdueTasks")
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple("Alice", 2L, 2L, 0L),
                        org.assertj.core.groups.Tuple.tuple("Bob", 3L, 1L, 2L),
                        org.assertj.core.groups.Tuple.tuple("Carol", 0L, 0L, 0L));
        assertThat(stats.getMembers().get(0).getProjectRole()).isEqualTo(ProjectMember.Role.OWNER);

        assertThat(stats.getLabels()).extracting("title", "totalTasks", "doneTasks")
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple("backend", 2L, 1L),
                        org.assertj.core.groups.Tuple.tuple("UI", 1L, 0L));

        // newest completion first, undated ones last
        assertThat(stats.getRecentlyCompleted()).extracting(TaskWithAssigneesDto::getId)
                .containsExactly(doneThisWeek.getId(), doneLongAgo.getId());
        assertThat(stats.getRecentlyCompleted().get(0).getCompletedAt()).isEqualTo(now);
        // most overdue first
        assertThat(stats.getOverdue()).extracting(TaskWithAssigneesDto::getId)
                .containsExactly(overdueOlder.getId(), overdueCritical.getId());
        assertThat(stats.getOverdue().get(1).getAssignees()).hasSize(1);

        assertThat(stats.getCompletedPerWeek()).hasSize(ProjectStatisticsServiceImpl.WEEKS_SHOWN);
        assertThat(stats.getCompletedPerWeek().get(ProjectStatisticsServiceImpl.WEEKS_SHOWN - 1).getCompletedTasks())
                .isEqualTo(1);
    }

    @Test
    void getStatistics_ofAnEmptyProject_isAllZeros() {
        loggedInMember();
        when(taskRepository.findWithAssigneesAndLabelsByProjectId(PROJECT_ID)).thenReturn(List.of());

        ProjectStatisticsDto stats = statisticsService.getStatistics(PROJECT_ID);

        assertThat(stats.getTotalTasks()).isZero();
        assertThat(stats.getCompletionPercent()).isZero();
        assertThat(stats.getTasksByStatus()).hasSize(TaskStatus.values().length).allSatisfy((s, n) -> assertThat(n).isZero());
        assertThat(stats.getOpenTasksByPriority()).doesNotContainKey("NONE");
        assertThat(stats.getMembers()).hasSize(3);
        assertThat(stats.getLabels()).isEmpty();
        assertThat(stats.getCompletedPerWeek()).allSatisfy(week -> assertThat(week.getCompletedTasks()).isZero());
    }

    @Test
    void getStatistics_forbiddenForNonMembers() {
        when(projectRepository.existsById(PROJECT_ID)).thenReturn(true);
        when(userService.getLoggedInUserId()).thenReturn(USER_ID);
        when(projectMemberRepository.existsByUserIdAndProjectId(USER_ID, PROJECT_ID)).thenReturn(false);

        assertThatThrownBy(() -> statisticsService.getStatistics(PROJECT_ID)).isInstanceOf(ForbiddenException.class);
        verify(taskRepository, never()).findWithAssigneesAndLabelsByProjectId(any());
    }

    @Test
    void getStatistics_ofAMissingProject_isNotFound() {
        when(projectRepository.existsById(PROJECT_ID)).thenReturn(false);

        assertThatThrownBy(() -> statisticsService.getStatistics(PROJECT_ID))
                .isInstanceOf(EntityNotFoundException.class);
    }

    @Test
    void completedPerWeek_bucketsByMondayAndDropsOlderWeeks() {
        LocalDate wednesday = LocalDate.of(2026, 12, 2);
        LocalDate monday = wednesday.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        List<Task> tasks = List.of(
                task(TaskStatus.DONE, null, null, monday.atStartOfDay()),
                task(TaskStatus.DONE, null, null, wednesday.atTime(10, 0)),
                task(TaskStatus.DONE, null, null, monday.minusDays(1).atTime(23, 59)), // Sunday: previous week
                task(TaskStatus.DONE, null, null, monday.minusWeeks(8).atStartOfDay()), // outside the window
                task(TaskStatus.TODO, null, null, wednesday.atStartOfDay())); // not done any more

        List<WeeklyCompletionDto> weeks = ProjectStatisticsServiceImpl.completedPerWeek(tasks, wednesday);

        assertThat(weeks).hasSize(8);
        assertThat(weeks.get(0).getWeekStart()).isEqualTo(monday.minusWeeks(7));
        assertThat(weeks.get(7)).isEqualTo(new WeeklyCompletionDto(monday, 2));
        assertThat(weeks.get(6)).isEqualTo(new WeeklyCompletionDto(monday.minusWeeks(1), 1));
        assertThat(weeks).extracting(WeeklyCompletionDto::getCompletedTasks).containsExactly(0L, 0L, 0L, 0L, 0L, 0L, 1L, 2L);
    }

    @Test
    void isOverdue_ignoresDoneTasksAndTasksWithoutDeadline() {
        assertThat(ProjectStatisticsServiceImpl.isOverdue(task(TaskStatus.TODO, null, now.minusMinutes(1), null), now))
                .isTrue();
        assertThat(ProjectStatisticsServiceImpl.isOverdue(task(TaskStatus.DONE, null, now.minusDays(1), null), now))
                .isFalse();
        assertThat(ProjectStatisticsServiceImpl.isOverdue(task(TaskStatus.TODO, null, null, null), now)).isFalse();
        assertThat(ProjectStatisticsServiceImpl.isOverdue(task(TaskStatus.TODO, null, now.plusDays(1), null), now))
                .isFalse();
    }
}
