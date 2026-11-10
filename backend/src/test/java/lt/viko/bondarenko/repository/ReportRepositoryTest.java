package lt.viko.bondarenko.repository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import lt.viko.bondarenko.dto.report.FilterDto;
import lt.viko.bondarenko.entity.Report;
import lt.viko.bondarenko.entity.User;
import lt.viko.bondarenko.enums.report.ReportStatus;
import lt.viko.bondarenko.enums.report.ReportType;
import lt.viko.bondarenko.util.ReportSpecification;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.TestPropertySource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@TestPropertySource(properties = {
        "spring.flyway.enabled=false",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.properties.hibernate.generate_statistics=true"
})
class ReportRepositoryTest {

    @Autowired
    private EntityManager em;
    @Autowired
    private EntityManagerFactory emf;
    @Autowired
    private ReportRepository reportRepository;

    @Test
    void filteredReportPage_fetchesReporterAndAccusedWithThePage() {
        for (int i = 0; i < 3; i++) {
            User reporter = persistUser("reporter" + i + "@x.lt");
            User accused = persistUser("accused" + i + "@x.lt");
            em.persist(Report.builder().reporter(reporter).accused(accused).reportType(ReportType.values()[0])
                    .reportStatus(ReportStatus.OPEN).evidences(List.of()).build());
        }
        em.flush();
        em.clear();
        Statistics statistics = emf.unwrap(SessionFactory.class).getStatistics();
        statistics.clear();

        Page<Report> page = reportRepository.findAll(
                new ReportSpecification(new FilterDto(null, null, null, ReportStatus.OPEN)), PageRequest.of(0, 10));
        page.forEach(report -> {
            report.getReporter().getEmail();
            report.getAccused().getEmail();
        });

        assertThat(page.getContent()).hasSize(3);
        // a single select (the page is not full, so no count query) instead of 1 + 2 per report
        assertThat(statistics.getPrepareStatementCount()).isEqualTo(1);
    }

    private User persistUser(String email) {
        User user = User.builder().email(email).firstName("F").lastName("L").password("p").build();
        em.persist(user);
        return user;
    }
}
