package lt.viko.bondarenko.service.serviceimpl;

import lt.viko.bondarenko.dto.task.response.TaskDiscussionMessageDto;
import lt.viko.bondarenko.dto.task.response.TaskDto;
import lt.viko.bondarenko.dto.task.response.TaskLabelDto;
import lt.viko.bondarenko.dto.task.response.TaskWithAssigneesDto;
import lt.viko.bondarenko.dto.task.response.TaskWithLabelsDto;
import lt.viko.bondarenko.entity.MemberTaskAssignment;
import lt.viko.bondarenko.entity.Project;
import lt.viko.bondarenko.entity.ProjectMember;
import lt.viko.bondarenko.entity.Task;
import lt.viko.bondarenko.entity.TaskDiscussionMessage;
import lt.viko.bondarenko.entity.TaskLabel;
import lt.viko.bondarenko.enums.TaskStatus;
import lt.viko.bondarenko.exception.AlreadyExistsException;
import lt.viko.bondarenko.exception.EntityNotFoundException;
import lt.viko.bondarenko.exception.ForbiddenException;
import lt.viko.bondarenko.exception.InvalidInputException;
import lt.viko.bondarenko.mappper.TaskMapper;
import lt.viko.bondarenko.repository.MemberTaskAssignmentRepository;
import lt.viko.bondarenko.repository.ProjectMemberRepository;
import lt.viko.bondarenko.repository.ProjectRepository;
import lt.viko.bondarenko.repository.TaskDiscussionMessageRepository;
import lt.viko.bondarenko.repository.TaskLabelRepository;
import lt.viko.bondarenko.repository.TaskRepository;
import lt.viko.bondarenko.service.NotificationService;
import lt.viko.bondarenko.service.ProjectStatisticsService;
import lt.viko.bondarenko.service.TaskService;
import lt.viko.bondarenko.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

@Service
@Transactional
@RequiredArgsConstructor
public class TaskServiceImpl implements TaskService {

    static final String MODIFY_DENIED_MESSAGE = "Permission denied. Only OWNER or MANAGER can modify tasks.";
    static final String FOREIGN_COMMENT_MESSAGE =
            "You can only delete your own comments. Owners and managers can delete any comment.";

    private final TaskRepository taskRepository;
    private final TaskLabelRepository taskLabelRepository;
    private final TaskDiscussionMessageRepository taskDiscussionMessageRepository;
    private final MemberTaskAssignmentRepository memberTaskAssignmentRepository;
    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final UserService userService;
    private final NotificationService notificationService;
    private final ProjectStatisticsService projectStatisticsService;
    private final TaskMapper taskMapper;

    @Override
    public TaskDto createTask(TaskDto taskDto) {
        Project project = projectRepository.findById(taskDto.getProjectId())
                .orElseThrow(() -> new EntityNotFoundException("Project not found with ID: " + taskDto.getProjectId()));
        requireOwnerOrManager(project.getId(), MODIFY_DENIED_MESSAGE);
        validateTitle(taskDto.getTitle());

        Task task = new Task();
        taskMapper.updateTaskFromDto(taskDto, task);
        task.setProject(project);
        recordCompletion(task, null);

        TaskDto created = taskMapper.toTaskDto(taskRepository.save(task));
        projectStatisticsService.evictStatistics(project.getId());
        return created;
    }

    @Override
    public TaskDto updateTask(Long taskId, TaskDto taskDto) {
        Task task = findTask(taskId);
        requireOwnerOrManager(projectIdOf(task), MODIFY_DENIED_MESSAGE);
        validateTitle(taskDto.getTitle());

        TaskStatus previousStatus = task.getStatus();
        taskMapper.updateTaskFromDto(taskDto, task);
        recordCompletion(task, previousStatus);
        taskRepository.save(task);
        projectStatisticsService.evictStatistics(projectIdOf(task));
        return taskMapper.toTaskDto(task);
    }

    @Override
    public TaskDto updateTaskStatus(Long taskId, String status) {
        Task task = findTask(taskId);
        requireOwnerOrManager(projectIdOf(task), MODIFY_DENIED_MESSAGE);

        TaskStatus previousStatus = task.getStatus();
        task.setStatus(parseStatus(status));
        recordCompletion(task, previousStatus);
        taskRepository.save(task);
        projectStatisticsService.evictStatistics(projectIdOf(task));
        return taskMapper.toTaskDto(task);
    }

    @Override
    public List<TaskWithAssigneesDto> getTasksByProject(Long projectId) {
        requireMembershipForTaskList(projectId);
        return taskRepository.findByProjectId(projectId).stream()
                .map(taskMapper::toTaskWithAssigneesDto)
                .toList();
    }

    @Override
    public List<TaskWithAssigneesDto> getTasksByProjectAndStatus(Long projectId, String status) {
        requireMembershipForTaskList(projectId);
        return taskRepository.findByProjectIdAndStatus(projectId, parseStatus(status)).stream()
                .map(taskMapper::toTaskWithAssigneesDto)
                .toList();
    }

    @Override
    public boolean deleteTask(Long taskId) {
        Task task = findTask(taskId);
        requireOwnerOrManager(projectIdOf(task), MODIFY_DENIED_MESSAGE);
        taskRepository.deleteById(taskId);
        projectStatisticsService.evictStatistics(projectIdOf(task));
        return true;
    }

    // Labels are not bound to any project on creation, so no permission check is needed.
    @Override
    public TaskLabelDto createLabel(TaskLabelDto taskLabelDto) {
        return taskMapper.toTaskLabelDto(taskLabelRepository.save(taskMapper.toTaskLabel(taskLabelDto)));
    }

    @Override
    public TaskLabelDto updateLabel(Long labelId, TaskLabelDto taskLabelDto) {
        return taskLabelRepository.findById(labelId).map(label -> {
            // A label belongs to the project of the tasks it is attached to.
            Long projectId = label.getTasks().stream()
                    .findFirst()
                    .map(this::projectIdOf)
                    .orElseThrow(() -> new EntityNotFoundException("No associated task found for label"));
            requireMember(projectId);

            label.setTitle(taskLabelDto.getTitle());
            label.setColor(taskLabelDto.getColor());
            taskLabelRepository.save(label);
            label.getTasks().stream().map(this::projectIdOf).distinct()
                    .forEach(projectStatisticsService::evictStatistics);
            return taskMapper.toTaskLabelDto(label);
        }).orElse(null);
    }

    @Override
    public boolean deleteFreeLabel(Long labelId) {
        if (!taskLabelRepository.existsById(labelId))
            return false;
        taskLabelRepository.deleteById(labelId);
        return true;
    }

    @Override
    public TaskWithLabelsDto addLabelToTask(Long taskId, Long labelId) {
        Task task = findTask(taskId);
        requireMember(projectIdOf(task));
        TaskLabel label = findLabel(labelId);

        task.getLabels().add(label);
        taskRepository.save(task);
        projectStatisticsService.evictStatistics(projectIdOf(task));
        return taskMapper.toTaskWithLabelsDto(task);
    }

    @Override
    public TaskWithLabelsDto removeLabelFromTask(Long taskId, Long labelId) {
        Task task = findTask(taskId);
        requireMember(projectIdOf(task));
        TaskLabel label = findLabel(labelId);

        if (!task.getLabels().remove(label))
            throw new InvalidInputException("Label is not associated with this task.");
        taskRepository.save(task);
        projectStatisticsService.evictStatistics(projectIdOf(task));

        if (label.getTasks().isEmpty())
            taskLabelRepository.delete(label);

        return taskMapper.toTaskWithLabelsDto(task);
    }

    @Override
    public List<TaskLabelDto> getLabelsForTask(Long taskId) {
        Task task = findTask(taskId);
        requireMember(projectIdOf(task));
        return task.getLabels().stream()
                .map(taskMapper::toTaskLabelDto)
                .toList();
    }

    @Override
    public TaskWithLabelsDto getTaskWithLabels(Long taskId) {
        Task task = findTask(taskId);
        requireMember(projectIdOf(task));
        return taskMapper.toTaskWithLabelsDto(task);
    }

    @Override
    public TaskDiscussionMessageDto addMessageToTask(Long taskId, TaskDiscussionMessageDto messageDto) {
        Task task = findTask(taskId);
        ProjectMember author = requireMember(projectIdOf(task));

        TaskDiscussionMessage message = taskMapper.toTaskDiscussionMessage(messageDto);
        message.setTask(task);
        message.setAuthor(author);

        return taskMapper.toTaskDiscussionMessageDto(taskDiscussionMessageRepository.save(message));
    }

    @Override
    public boolean deleteMessage(Long messageId) {
        TaskDiscussionMessage message = taskDiscussionMessageRepository.findById(messageId)
                .orElseThrow(() -> new EntityNotFoundException("Message not found"));
        // checked against the comment's own project, so another project's comment id does not help
        ProjectMember member = requireMember(projectIdOf(message.getTask()));
        boolean isAuthor = message.getAuthor() != null && Objects.equals(message.getAuthor().getId(), member.getId());
        if (!isAuthor && member.getProjectRole() == ProjectMember.Role.USER)
            throw new ForbiddenException(FOREIGN_COMMENT_MESSAGE);

        taskDiscussionMessageRepository.deleteById(messageId);
        return true;
    }

    @Override
    public List<TaskDiscussionMessageDto> getAllMessagesForTask(Long taskId) {
        Task task = findTask(taskId);
        requireMember(projectIdOf(task));
        return taskDiscussionMessageRepository.findByTaskId(taskId).stream()
                .map(taskMapper::toTaskDiscussionMessageDto)
                .toList();
    }

    @Override
    public TaskWithAssigneesDto assignMemberToTask(Long taskId, Long memberId) {
        Task task = findTask(taskId);
        requireOwnerOrManager(projectIdOf(task), MODIFY_DENIED_MESSAGE);
        ProjectMember member = findProjectMember(memberId);

        if (!Objects.equals(member.getProject().getId(), projectIdOf(task)))
            throw new InvalidInputException("This account is not a member");

        if (memberTaskAssignmentRepository.existsByTaskAndMember(task, member))
            throw new AlreadyExistsException("Member is already assigned to this task.");

        MemberTaskAssignment assignment = new MemberTaskAssignment();
        assignment.setTask(task);
        assignment.setMember(member);
        assignment.setAssignedOn(LocalDateTime.now());
        memberTaskAssignmentRepository.save(assignment);
        projectStatisticsService.evictStatistics(projectIdOf(task));

        notificationService.createNotification(member.getUser(), "New task",
                "You have been assigned a new task #" + task.getId());
        return taskMapper.toTaskWithAssigneesDto(task);
    }

    @Override
    public void unassignMemberFromTask(Long taskId, Long memberId) {
        Task task = findTask(taskId);
        requireOwnerOrManager(projectIdOf(task), MODIFY_DENIED_MESSAGE);
        ProjectMember member = findProjectMember(memberId);

        MemberTaskAssignment assignment = memberTaskAssignmentRepository.findByTaskAndMember(task, member)
                .orElseThrow(() -> new EntityNotFoundException("Member is not assigned to this task."));
        memberTaskAssignmentRepository.delete(assignment);
        projectStatisticsService.evictStatistics(projectIdOf(task));
    }

    @Override
    public TaskWithAssigneesDto getAllAssigneesForTask(Long taskId) {
        Task task = findTask(taskId);
        requireMember(projectIdOf(task));
        return taskMapper.toTaskWithAssigneesDto(task);
    }

    /** Any project member (OWNER, MANAGER or USER) passes. */
    private ProjectMember requireMember(Long projectId) {
        return projectMemberRepository.findByUserIdAndProjectId(userService.getLoggedInUserId(), projectId)
                .orElseThrow(() -> new ForbiddenException("User is not a member of this project"));
    }

    /**
     * Only OWNER and MANAGER pass. Besides modifications, this also guards comments and
     * Only OWNER and MANAGER pass: creating, editing and deleting tasks, changing their status and
     * assigning members.
     */
    private ProjectMember requireOwnerOrManager(Long projectId, String deniedMessage) {
        ProjectMember member = requireMember(projectId);
        if (member.getProjectRole() == ProjectMember.Role.USER)
            throw new ForbiddenException(deniedMessage);
        return member;
    }

    private void requireMembershipForTaskList(Long projectId) {
        if (!projectMemberRepository.existsByUserIdAndProjectId(userService.getLoggedInUserId(), projectId))
            throw new ForbiddenException("Permission denied. User is not a member of this project.");
    }

    private Task findTask(Long taskId) {
        return taskRepository.findById(taskId)
                .orElseThrow(() -> new EntityNotFoundException("Task not found with ID: " + taskId));
    }

    private TaskLabel findLabel(Long labelId) {
        return taskLabelRepository.findById(labelId)
                .orElseThrow(() -> new EntityNotFoundException("Label not found"));
    }

    private ProjectMember findProjectMember(Long memberId) {
        return projectMemberRepository.findById(memberId)
                .orElseThrow(() -> new EntityNotFoundException("Project member not found with ID: " + memberId));
    }

    private Long projectIdOf(Task task) {
        return task.getProject().getId();
    }

    /** tasks.title is NOT NULL VARCHAR(255): reject bad titles with 400 instead of a database error. */
    static void validateTitle(String title) {
        if (title == null || title.isBlank())
            throw new InvalidInputException("Title cannot be empty");
        if (title.length() > 255)
            throw new InvalidInputException("Title cannot exceed 255 characters");
    }

    /**
     * Keeps {@code completedAt} in line with the status: stamped when the task moves to DONE, cleared when it is
     * reopened, and left alone while it stays DONE (so editing a done task does not move its completion date).
     */
    static void recordCompletion(Task task, TaskStatus previousStatus) {
        if (task.getStatus() != TaskStatus.DONE)
            task.setCompletedAt(null);
        else if (previousStatus != TaskStatus.DONE)
            task.setCompletedAt(LocalDateTime.now());
    }

    static TaskStatus parseStatus(String status) {
        if (status == null)
            throw new InvalidInputException("task status", null);
        try {
            return TaskStatus.valueOf(status.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new InvalidInputException("task status", status);
        }
    }
}
