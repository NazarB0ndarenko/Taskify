package lt.viko.bondarenko.repository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import lt.viko.bondarenko.entity.Project;
import lt.viko.bondarenko.entity.ProjectConfiguration;
import lt.viko.bondarenko.entity.ProjectInteraction;
import lt.viko.bondarenko.entity.ProjectMember;
import lt.viko.bondarenko.entity.User;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.TestPropertySource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Boots the JPA layer on in-memory H2 (schema generated from the entities, Flyway off) to check that the
 * custom repository methods are valid and that page mapping needs a constant number of queries.
 */
@DataJpaTest
@TestPropertySource(properties = {
        "spring.flyway.enabled=false",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.properties.hibernate.generate_statistics=true"
})
class ProjectQueriesRepositoryTest {

    private static final int PROJECTS = 4;

    @Autowired
    private EntityManager em;
    @Autowired
    private EntityManagerFactory emf;
    @Autowired
    private ProjectRepository projectRepo;
    @Autowired
    private ProjectMemberRepository memberRepo;
    @Autowired
    private ProjectInteractionRepository interactionRepo;

    private User viewer;
    private Statistics statistics;

    @BeforeEach
    void setUp() {
        viewer = persistUser("viewer@x.lt");
        for (int i = 0; i < PROJECTS; i++) {
            Project project = Project.builder().title("Project " + i).description("d").build();
            em.persist(project);
            em.persist(ProjectConfiguration.builder().project(project).isPublic(true).maxParticipants(5).build());
            em.persist(ProjectMember.builder().project(project).user(persistUser("owner" + i + "@x.lt"))
                    .projectRole(ProjectMember.Role.OWNER).build());
            if (i == 0)
                em.persist(ProjectMember.builder().project(project).user(viewer).build());
            if (i == 1)
                em.persist(ProjectInteraction.builder().project(project).user(viewer)
                        .type(ProjectInteraction.Type.APPLICATION).status(ProjectInteraction.Status.PENDING).build());
        }
        em.flush();
        em.clear();

        statistics = emf.unwrap(SessionFactory.class).getStatistics();
        statistics.clear();
    }

    private User persistUser(String email) {
        User user = User.builder().email(email).firstName("F").lastName("L").password("p").build();
        em.persist(user);
        return user;
    }

    @Test
    void pageOfPublicProjects_isMappedWithConstantNumberOfQueries() {
        Page<Project> page = projectRepo.findAllByConfigIsPublicTrue(PageRequest.of(0, 10, Sort.by("title")));
        List<Long> ids = page.map(Project::getId).getContent();

        List<ProjectMember> memberships = memberRepo.findByUserIdAndProjectIdIn(viewer.getId(), ids);
        List<ProjectInteraction> pending = interactionRepo.findByUserIdAndStatusAndProjectIdIn(viewer.getId(),
                ProjectInteraction.Status.PENDING, ids);
        List<ProjectMember> owners = memberRepo.findByProjectIdInAndProjectRole(ids, ProjectMember.Role.OWNER);
        owners.forEach(owner -> owner.getUser().getEmail());
        page.forEach(project -> project.getConfig().getIsPublic());

        assertThat(page.getContent()).hasSize(PROJECTS);
        assertThat(memberships).hasSize(1);
        assertThat(pending).hasSize(1);
        assertThat(owners).hasSize(PROJECTS);
        // page + 3 batch queries + the viewer's own user row; never grows with the number of projects
        assertThat(statistics.getPrepareStatementCount()).isLessThanOrEqualTo(6);
    }

    @Test
    void projectsOfUser_andMembersPage_work() {
        Page<Project> projects = projectRepo.findProjectsByUserId(viewer.getId(), PageRequest.of(0, 5));
        assertThat(projects.getContent()).extracting(Project::getTitle).containsExactly("Project 0");

        Long projectId = projects.getContent().get(0).getId();
        assertThat(memberRepo.findByProjectId(projectId, PageRequest.of(0, 5)).getContent()).hasSize(2);
        assertThat(memberRepo.findUsersByProjectId(projectId)).extracting(User::getEmail)
                .contains("viewer@x.lt");
    }
}
