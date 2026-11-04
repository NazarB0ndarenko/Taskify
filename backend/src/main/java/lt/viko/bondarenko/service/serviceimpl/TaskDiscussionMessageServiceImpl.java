package lt.viko.bondarenko.service.serviceimpl;

import lt.viko.bondarenko.entity.Task;
import lt.viko.bondarenko.entity.TaskDiscussionMessage;
import lt.viko.bondarenko.repository.TaskDiscussionMessageRepository;
import lt.viko.bondarenko.repository.TaskRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class TaskDiscussionMessageServiceImpl {

    private final TaskDiscussionMessageRepository taskDiscussionMessageRepository;
    private final TaskRepository taskRepository;

    // Method to add a new comment on a task
    public TaskDiscussionMessage addComment(Long taskId, String message) {
        Task task = taskRepository.findById(taskId).orElseThrow(() -> new IllegalArgumentException("Task not found"));
        TaskDiscussionMessage newMessage = new TaskDiscussionMessage();
        newMessage.setTask(task);
        newMessage.setMessage(message);
        newMessage.setPostedAt(LocalDateTime.now());
        return taskDiscussionMessageRepository.save(newMessage);
    }

    // Method to fetch all comments for a task
    public Iterable<TaskDiscussionMessage> getComments(Long taskId) {
        return taskDiscussionMessageRepository.findByTaskId(taskId);
    }
}
