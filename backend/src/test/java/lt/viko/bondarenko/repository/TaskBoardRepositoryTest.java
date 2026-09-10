package lt.viko.bondarenko.repository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import lt.viko.bondarenko.entity.MemberTaskAssignment;
import lt.viko.bondarenko.entity.Project;
import lt.viko.bondarenko.entity.ProjectConfiguration;
import lt.viko.bondarenko.entity.ProjectMember;
import lt.viko.bondarenko.entity.Task;
import lt.viko.bondarenko.entity.User;
import lt.viko.bondarenko.enums.TaskStatus;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.TestPropertySource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@TestPropertySource(properties = {
        "spring.flyway.enabled=false",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.properties.hibernate.generate_statistics=true"
})
class TaskBoardRepositoryTest {

    @Autowired
    private EntityManager em;
    @Autowired
    private EntityManagerFactory emf;
    @Autowired
    private TaskRepository taskRepository;

    @Test
    void boardColumn_loadsTasksWithTheirAssigneesInOneQuery() {
        Project project = Project.builder().title("Board").build();
        em.persist(project);
        em.persist(ProjectConfiguration.builder().project(project).isPublic(true).maxParticipants(10).build());
        for (int i = 0; i < 4; i++) {
            User user = User.builder().email("m" + i + "@x.lt").firstName("M" + i).lastName("L").password("p").build();
            em.persist(user);
            ProjectMember member = ProjectMember.builder().project(project).user(user).build();
            em.persist(member);
            Task task = new Task();
            task.setTitle("Task " + i);
            task.setStatus(TaskStatus.TODO);
            task.setProject(project);
            em.persist(task);
            MemberTaskAssignment assignment = new MemberTaskAssignment();
            assignment.setTask(task);
            assignment.setMember(member);
            em.persist(assignment);
        }
        em.flush();
        em.clear();
        Statistics statistics = emf.unwrap(SessionFactory.class).getStatistics();
        statistics.clear();

        List<Task> tasks = taskRepository.findByProjectIdAndStatus(project.getId(), TaskStatus.TODO);
        tasks.forEach(task -> task.getMemberAssignments()
                .forEach(assignment -> assignment.getMember().getUser().getEmail()));

        assertThat(tasks).hasSize(4).allSatisfy(task -> assertThat(task.getMemberAssignments()).hasSize(1));
        // tasks, assignments, members and users in one select (+ at most the project/config, loaded once)
        assertThat(statistics.getPrepareStatementCount()).isLessThanOrEqualTo(3);
    }
}
