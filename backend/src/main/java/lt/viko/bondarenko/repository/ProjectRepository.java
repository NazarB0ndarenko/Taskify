package lt.viko.bondarenko.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import lt.viko.bondarenko.entity.Project;

public interface ProjectRepository extends JpaRepository<Project, Long> {

    Boolean existsByIdAndConfigIsPublicTrue(Long projectId);

    Long countAllByConfigIsPublicTrue();

    // Project.config is the inverse side of a one-to-one and is always loaded, so it is fetched in the same
    // query instead of with one extra select per project on the page.
    @EntityGraph(attributePaths = "config")
    Page<Project> findAllByConfigIsPublicTrue(Pageable pageable);

    @EntityGraph(attributePaths = "config")
    @Query("SELECT p FROM Project p JOIN p.members pm WHERE pm.user.id = :userId")
    Page<Project> findProjectsByUserId(@Param("userId") Long userId, Pageable pageable);
}
