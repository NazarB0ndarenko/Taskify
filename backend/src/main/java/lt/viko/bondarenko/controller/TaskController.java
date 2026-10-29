package lt.viko.bondarenko.controller;

import lombok.RequiredArgsConstructor;
import lt.viko.bondarenko.dto.task.response.TaskDiscussionMessageDto;
import lt.viko.bondarenko.dto.task.response.TaskDto;
import lt.viko.bondarenko.dto.task.response.TaskLabelDto;
import lt.viko.bondarenko.dto.task.response.TaskWithAssigneesDto;
import lt.viko.bondarenko.dto.task.response.TaskWithLabelsDto;
import lt.viko.bondarenko.service.TaskService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/tasks")
public class TaskController {

    private final TaskService taskService;

    @PostMapping("/add")
    public ResponseEntity<TaskDto> createTask(@RequestBody TaskDto taskDto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(taskService.createTask(taskDto));
    }

    @PutMapping("/update/{taskId}")
    public ResponseEntity<TaskDto> updateTask(@PathVariable Long taskId, @RequestBody TaskDto taskDto) {
        return ResponseEntity.ok(taskService.updateTask(taskId, taskDto));
    }

    @GetMapping("/projects/{projectId}")
    public ResponseEntity<List<TaskWithAssigneesDto>> getTasksByProject(@PathVariable Long projectId) {
        return ResponseEntity.ok(taskService.getTasksByProject(projectId));
    }

    @PutMapping("/update-status/{id}")
    public ResponseEntity<TaskDto> updateTaskStatus(@PathVariable("id") Long taskId,
            @RequestBody Map<String, String> requestBody) {
        return ResponseEntity.ok(taskService.updateTaskStatus(taskId, requestBody.get("status")));
    }

    @GetMapping("/projects/{projectId}/status/{status}")
    public ResponseEntity<List<TaskWithAssigneesDto>> getTasksByProjectAndStatus(@PathVariable Long projectId,
            @PathVariable String status) {
        return ResponseEntity.ok(taskService.getTasksByProjectAndStatus(projectId, status));
    }

    @DeleteMapping("/delete/{taskId}")
    public ResponseEntity<Void> deleteTask(@PathVariable Long taskId) {
        taskService.deleteTask(taskId);
        return ResponseEntity.noContent().build();
    }

    // Not bound to any task or project, no permission needed
    @PostMapping("/labels/add")
    public ResponseEntity<TaskLabelDto> createLabel(@RequestBody TaskLabelDto taskLabelDto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(taskService.createLabel(taskLabelDto));
    }

    // Updates a label, that was added to some task (by addLabelToTask)
    @PutMapping("/labels/{labelId}")
    public ResponseEntity<TaskLabelDto> updateLabel(@PathVariable Long labelId,
            @RequestBody TaskLabelDto taskLabelDto) {
        TaskLabelDto updatedLabel = taskService.updateLabel(labelId, taskLabelDto);
        return updatedLabel != null ? ResponseEntity.ok(updatedLabel) : ResponseEntity.notFound().build();
    }

    @DeleteMapping("/labels/delete/{labelId}")
    public ResponseEntity<Void> deleteFreeLabel(@PathVariable Long labelId) {
        boolean isDeleted = taskService.deleteFreeLabel(labelId);
        return isDeleted ? ResponseEntity.noContent().build() : ResponseEntity.notFound().build();
    }

    @PostMapping("/{taskId}/labels/{labelId}/addToTask")
    public ResponseEntity<TaskWithLabelsDto> addLabelToTask(@PathVariable Long taskId, @PathVariable Long labelId) {
        return ResponseEntity.ok(taskService.addLabelToTask(taskId, labelId));
    }

    @DeleteMapping("/{taskId}/labels/deleteFromTask/{labelId}")
    public ResponseEntity<TaskWithLabelsDto> removeLabelFromTask(@PathVariable Long taskId,
            @PathVariable Long labelId) {
        return ResponseEntity.ok(taskService.removeLabelFromTask(taskId, labelId));
    }

    @GetMapping("/{taskId}/labels")
    public ResponseEntity<List<TaskLabelDto>> getLabelsForTask(@PathVariable Long taskId) {
        return ResponseEntity.ok(taskService.getLabelsForTask(taskId));
    }

    @GetMapping("/{taskId}/taskWithLabels")
    public ResponseEntity<TaskWithLabelsDto> getTaskWithLabels(@PathVariable Long taskId) {
        return ResponseEntity.ok(taskService.getTaskWithLabels(taskId));
    }

    @PostMapping("/{taskId}/messages/add")
    public ResponseEntity<TaskDiscussionMessageDto> addMessageToTask(@PathVariable Long taskId,
            @RequestBody TaskDiscussionMessageDto messageDto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(taskService.addMessageToTask(taskId, messageDto));
    }

    @DeleteMapping("/messages/delete/{messageId}")
    public ResponseEntity<Void> deleteMessage(@PathVariable Long messageId) {
        taskService.deleteMessage(messageId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{taskId}/messages")
    public ResponseEntity<List<TaskDiscussionMessageDto>> getAllMessagesForTask(@PathVariable Long taskId) {
        return ResponseEntity.ok(taskService.getAllMessagesForTask(taskId));
    }

    @PostMapping("/{taskId}/assign/{memberId}")
    public ResponseEntity<TaskWithAssigneesDto> assignMemberToTask(@PathVariable Long taskId,
            @PathVariable Long memberId) {
        return ResponseEntity.ok(taskService.assignMemberToTask(taskId, memberId));
    }

    @DeleteMapping("/{taskId}/unassign/{memberId}")
    public ResponseEntity<Void> unassignMemberFromTask(@PathVariable Long taskId, @PathVariable Long memberId) {
        taskService.unassignMemberFromTask(taskId, memberId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{taskId}/assignees")
    public ResponseEntity<TaskWithAssigneesDto> getAllAssigneesForTask(@PathVariable Long taskId) {
        return ResponseEntity.ok(taskService.getAllAssigneesForTask(taskId));
    }
}
