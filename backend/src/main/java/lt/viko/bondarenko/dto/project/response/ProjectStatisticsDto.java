package lt.viko.bondarenko.dto.project.response;

import lt.viko.bondarenko.dto.task.response.TaskWithAssigneesDto;
import lt.viko.bondarenko.enums.TaskStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/** Progress figures for one project, computed from its tasks when requested. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProjectStatisticsDto {
    private Long projectId;
    private LocalDateTime generatedAt;

    private long totalTasks;
    private long doneTasks;
    /** Share of DONE tasks, 0-100, rounded down; 0 for a project without tasks. */
    private int completionPercent;
    /** Not DONE and past their deadline. */
    private long overdueTasks;

    /** Every status, including the ones with no tasks. */
    private Map<TaskStatus, Long> tasksByStatus;
    /** Tasks that are not DONE, by priority (LOW..CRITICAL, plus NONE when some have no priority). */
    private Map<String, Long> openTasksByPriority;

    /** Completions per week (Monday-based), oldest first, ending with the current week. */
    private List<WeeklyCompletionDto> completedPerWeek;
    /** DONE tasks finished before completion dates were recorded, so they are missing from the weekly chart. */
    private long doneWithoutCompletionDate;

    private List<MemberStatisticsDto> members;
    private List<LabelStatisticsDto> labels;

    /** The most recently completed tasks, newest first. */
    private List<TaskWithAssigneesDto> recentlyCompleted;
    /** Overdue tasks, the most overdue first. */
    private List<TaskWithAssigneesDto> overdue;
}
