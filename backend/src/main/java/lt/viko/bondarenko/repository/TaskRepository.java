package lt.viko.bondarenko.repository;

import lt.viko.bondarenko.entity.Task;
import lt.viko.bondarenko.enums.TaskStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TaskRepository extends JpaRepository<Task, Long> {

    // the board shows each task's assignees, so they are loaded with the tasks instead of per card
    @EntityGraph(attributePaths = { "memberAssignments", "memberAssignments.member", "memberAssignments.member.user" })
    List<Task> findByProjectId(Long projectId);

    @EntityGraph(attributePaths = { "memberAssignments", "memberAssignments.member", "memberAssignments.member.user" })
    List<Task> findByProjectIdAndStatus(Long projectId, TaskStatus status);

    /** Project statistics count tasks per member and per label, so both are loaded with the tasks. */
    @EntityGraph(attributePaths = { "memberAssignments", "memberAssignments.member", "memberAssignments.member.user",
            "labels" })
    List<Task> findWithAssigneesAndLabelsByProjectId(Long projectId);
}
