package lt.viko.bondarenko.service.serviceimpl;

import lt.viko.bondarenko.dto.project.response.LabelStatisticsDto;
import lt.viko.bondarenko.dto.project.response.MemberStatisticsDto;
import lt.viko.bondarenko.dto.project.response.ProjectStatisticsDto;
import lt.viko.bondarenko.dto.project.response.WeeklyCompletionDto;
import lt.viko.bondarenko.entity.MemberTaskAssignment;
import lt.viko.bondarenko.entity.ProjectMember;
import lt.viko.bondarenko.entity.Task;
import lt.viko.bondarenko.entity.TaskLabel;
import lt.viko.bondarenko.enums.TaskPriority;
import lt.viko.bondarenko.enums.TaskStatus;
import lt.viko.bondarenko.exception.EntityNotFoundException;
import lt.viko.bondarenko.exception.ForbiddenException;
import lt.viko.bondarenko.mappper.ProjectStatisticsMapper;
import lt.viko.bondarenko.mappper.TaskMapper;
import lt.viko.bondarenko.repository.ProjectMemberRepository;
import lt.viko.bondarenko.repository.ProjectRepository;
import lt.viko.bondarenko.repository.TaskRepository;
import lt.viko.bondarenko.service.ProjectStatisticsService;
import lt.viko.bondarenko.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class ProjectStatisticsServiceImpl implements ProjectStatisticsService {

    static final int WEEKS_SHOWN = 8;
    static final int RECENTLY_COMPLETED_LIMIT = 10;
    static final int OVERDUE_LIMIT = 20;
    static final String NO_PRIORITY = "NONE";

    private final TaskRepository taskRepository;
    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final UserService userService;
    private final TaskMapper taskMapper;
    private final ProjectStatisticsMapper statisticsMapper;

    @Override
    public ProjectStatisticsDto getStatistics(Long projectId) {
        if (!projectRepository.existsById(projectId))
            throw new EntityNotFoundException("Project not found with ID: " + projectId);
        if (!projectMemberRepository.existsByUserIdAndProjectId(userService.getLoggedInUserId(), projectId))
            throw new ForbiddenException("Permission denied. User is not a member of this project.");

        LocalDateTime now = LocalDateTime.now();
        List<Task> tasks = taskRepository.findWithAssigneesAndLabelsByProjectId(projectId);
        List<ProjectMember> members = projectMemberRepository
                .findByProjectId(projectId, Pageable.unpaged(Sort.by("joinDate", "id")))
                .getContent();

        long done = tasks.stream().filter(ProjectStatisticsServiceImpl::isDone).count();
        List<Task> overdue = tasks.stream()
                .filter(task -> isOverdue(task, now))
                .sorted(Comparator.comparing(Task::getDeadline).thenComparing(Task::getId))
                .toList();

        return ProjectStatisticsDto.builder()
                .projectId(projectId)
                .generatedAt(now)
                .totalTasks(tasks.size())
                .doneTasks(done)
                .completionPercent(tasks.isEmpty() ? 0 : (int) (done * 100 / tasks.size()))
                .overdueTasks(overdue.size())
                .tasksByStatus(countByStatus(tasks))
                .openTasksByPriority(countOpenByPriority(tasks))
                .completedPerWeek(completedPerWeek(tasks, now.toLocalDate()))
                .doneWithoutCompletionDate(tasks.stream()
                        .filter(task -> isDone(task) && task.getCompletedAt() == null)
                        .count())
                .members(memberStatistics(members, tasks, now))
                .labels(labelStatistics(tasks))
                .recentlyCompleted(tasks.stream()
                        .filter(ProjectStatisticsServiceImpl::isDone)
                        .sorted(Comparator.comparing(Task::getCompletedAt,
                                Comparator.nullsLast(Comparator.reverseOrder())))
                        .limit(RECENTLY_COMPLETED_LIMIT)
                        .map(taskMapper::toTaskWithAssigneesDto)
                        .toList())
                .overdue(overdue.stream()
                        .limit(OVERDUE_LIMIT)
                        .map(taskMapper::toTaskWithAssigneesDto)
                        .toList())
                .build();
    }

    private static Map<TaskStatus, Long> countByStatus(List<Task> tasks) {
        Map<TaskStatus, Long> counts = new EnumMap<>(TaskStatus.class);
        for (TaskStatus status : TaskStatus.values())
            counts.put(status, 0L);
        // a task without a status has not been started, so it counts as TODO
        tasks.forEach(task -> counts.merge(statusOf(task), 1L, Long::sum));
        return counts;
    }

    private static Map<String, Long> countOpenByPriority(List<Task> tasks) {
        Map<String, Long> counts = new LinkedHashMap<>();
        for (TaskPriority priority : TaskPriority.values())
            counts.put(priority.name(), 0L);
        tasks.stream()
                .filter(task -> !isDone(task))
                .forEach(task -> counts.merge(
                        task.getPriority() == null ? NO_PRIORITY : task.getPriority().name(), 1L, Long::sum));
        return counts;
    }

    static List<WeeklyCompletionDto> completedPerWeek(List<Task> tasks, LocalDate today) {
        LocalDate currentWeek = weekStartOf(today);
        LocalDate firstWeek = currentWeek.minusWeeks(WEEKS_SHOWN - 1L);
        Map<LocalDate, Long> perWeek = tasks.stream()
                .filter(task -> isDone(task) && task.getCompletedAt() != null)
                .map(task -> weekStartOf(task.getCompletedAt().toLocalDate()))
                .filter(week -> !week.isBefore(firstWeek) && !week.isAfter(currentWeek))
                .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));

        List<WeeklyCompletionDto> weeks = new ArrayList<>(WEEKS_SHOWN);
        for (LocalDate week = firstWeek; !week.isAfter(currentWeek); week = week.plusWeeks(1))
            weeks.add(new WeeklyCompletionDto(week, perWeek.getOrDefault(week, 0L)));
        return weeks;
    }

    private List<MemberStatisticsDto> memberStatistics(List<ProjectMember> members, List<Task> tasks,
            LocalDateTime now) {
        Map<Long, List<Task>> tasksByMember = new LinkedHashMap<>();
        for (Task task : tasks)
            for (MemberTaskAssignment assignment : task.getMemberAssignments())
                tasksByMember.computeIfAbsent(assignment.getMember().getId(), id -> new ArrayList<>()).add(task);

        return members.stream()
                .map(member -> {
                    List<Task> assigned = tasksByMember.getOrDefault(member.getId(), List.of());
                    return statisticsMapper.toMemberStatisticsDto(member,
                            assigned.size(),
                            assigned.stream().filter(ProjectStatisticsServiceImpl::isDone).count(),
                            assigned.stream().filter(task -> isOverdue(task, now)).count());
                })
                .toList();
    }

    private List<LabelStatisticsDto> labelStatistics(List<Task> tasks) {
        Map<Long, TaskLabel> labels = new LinkedHashMap<>();
        Map<Long, long[]> counts = new LinkedHashMap<>(); // [total, done]
        for (Task task : tasks) {
            if (task.getLabels() == null)
                continue;
            for (TaskLabel label : task.getLabels()) {
                labels.putIfAbsent(label.getId(), label);
                long[] count = counts.computeIfAbsent(label.getId(), id -> new long[2]);
                count[0]++;
                if (isDone(task))
                    count[1]++;
            }
        }
        return labels.values().stream()
                .sorted(Comparator.comparing(TaskLabel::getTitle, Comparator.nullsLast(String::compareToIgnoreCase))
                        .thenComparing(TaskLabel::getId))
                .map(label -> {
                    long[] count = counts.get(label.getId());
                    return statisticsMapper.toLabelStatisticsDto(label, count[0], count[1]);
                })
                .toList();
    }

    private static TaskStatus statusOf(Task task) {
        return Objects.requireNonNullElse(task.getStatus(), TaskStatus.TODO);
    }

    private static boolean isDone(Task task) {
        return task.getStatus() == TaskStatus.DONE;
    }

    static boolean isOverdue(Task task, LocalDateTime now) {
        return !isDone(task) && task.getDeadline() != null && task.getDeadline().isBefore(now);
    }

    private static LocalDate weekStartOf(LocalDate date) {
        return date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }
}
