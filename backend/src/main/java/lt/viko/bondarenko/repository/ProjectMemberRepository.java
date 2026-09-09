package lt.viko.bondarenko.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import lt.viko.bondarenko.entity.ProjectMember;
import lt.viko.bondarenko.entity.User;

public interface ProjectMemberRepository extends JpaRepository<ProjectMember, Long> {

    Long countAllByUserId(Long userId);

    Long countAllByProjectId(Long projectId);

    Boolean existsByUserIdAndProjectId(Long userId, Long projectId);

    Boolean existsByUserIdAndProjectIdAndProjectRole(Long userId, Long projectId, ProjectMember.Role role);

    /** Members are always shown with their user details, so fetch the user in the same query. */
    @EntityGraph(attributePaths = "user")
    Page<ProjectMember> findByProjectId(Long projectId, Pageable pageable);

    @EntityGraph(attributePaths = "user")
    List<ProjectMember> findByProjectIdAndProjectRole(Long projectId, ProjectMember.Role role);

    /** Batch variant of {@link #findByProjectIdAndProjectRole} for mapping a page of projects at once. */
    @EntityGraph(attributePaths = "user")
    List<ProjectMember> findByProjectIdInAndProjectRole(Collection<Long> projectIds, ProjectMember.Role role);

    Optional<ProjectMember> findByUserIdAndProjectId(Long userId, Long projectId);

    /** Batch variant of {@link #findByUserIdAndProjectId} for mapping a page of projects at once. */
    List<ProjectMember> findByUserIdAndProjectIdIn(Long userId, Collection<Long> projectIds);

    @Query("SELECT pm.user FROM ProjectMember pm WHERE pm.project.id = :projectId")
    List<User> findUsersByProjectId(@Param("projectId") Long projectId);
}
