package lt.viko.bondarenko.repository;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import lt.viko.bondarenko.entity.ProjectInteraction;

public interface ProjectInteractionRepository extends JpaRepository<ProjectInteraction, Long> {

    /** A user's interactions are shown together with their project (and its owner, fetched separately). */
    @EntityGraph(attributePaths = { "project", "project.config" })
    List<ProjectInteraction> findAllByUserIdAndTypeAndStatus(Long userId, ProjectInteraction.Type type,
            ProjectInteraction.Status status);

    /** A project's interactions are shown together with the user who sent or received them. */
    @EntityGraph(attributePaths = "user")
    List<ProjectInteraction> findAllByProjectIdAndTypeAndStatus(Long projectId, ProjectInteraction.Type type,
            ProjectInteraction.Status status);

    Boolean existsByUserIdAndProjectIdAndStatus(Long userId, Long projectId, ProjectInteraction.Status status);

    /** Batch variant of {@link #existsByUserIdAndProjectIdAndStatus} for mapping a page of projects at once. */
    List<ProjectInteraction> findByUserIdAndStatusAndProjectIdIn(Long userId, ProjectInteraction.Status status,
            Collection<Long> projectIds);
}
