package lt.viko.bondarenko.repository;

import lt.viko.bondarenko.entity.Report;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ReportRepository extends JpaRepository<Report, Long>, JpaSpecificationExecutor<Report> {

    /** The moderator report list shows reporter/accused names, so fetch both users with the page. */
    @Override
    @EntityGraph(attributePaths = { "reporter", "accused" })
    Page<Report> findAll(Specification<Report> spec, Pageable pageable);

    /** A reporter's own reports list shows who was reported. */
    @EntityGraph(attributePaths = "accused")
    List<Report> findAllByReporterIdOrderByCreatedAtDesc(long reporterId);
}
