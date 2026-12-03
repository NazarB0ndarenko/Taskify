package lt.viko.bondarenko.mappper;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import lt.viko.bondarenko.dto.project.response.PublicProjectDto;
import lt.viko.bondarenko.dto.report.response.ReportInfoDto;
import lt.viko.bondarenko.dto.task.response.TaskDiscussionMessageDto;
import lt.viko.bondarenko.dto.task.response.TaskWithAssigneesDto;
import lt.viko.bondarenko.dto.user.request.CreateUserInfoDto;
import lt.viko.bondarenko.dto.user.response.UserRoleDto;
import lt.viko.bondarenko.entity.Evidence;
import lt.viko.bondarenko.entity.MemberTaskAssignment;
import lt.viko.bondarenko.entity.Project;
import lt.viko.bondarenko.entity.ProjectMember;
import lt.viko.bondarenko.entity.Report;
import lt.viko.bondarenko.entity.Task;
import lt.viko.bondarenko.entity.TaskDiscussionMessage;
import lt.viko.bondarenko.entity.User;
import lt.viko.bondarenko.enums.AuthProvider;
import lt.viko.bondarenko.enums.Role;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/** Verifies the non-trivial MapStruct mappings (nested sources, constants, omitted fields). */
class MapperTest {

    private final UserMapper userMapper = new UserMapperImpl();
    private final ProjectMapper projectMapper = new ProjectMapperImpl(userMapper);
    private final TaskMapper taskMapper = new TaskMapperImpl();
    private final ReportMapper reportMapper = new ReportMapperImpl();

    private final User owner = User.builder().id(1L).firstName("Ann").lastName("Lee").email("ann@x.lt").build();
    private final Project project = Project.builder().id(10L).title("Demo").description("d")
            .createdAt(LocalDateTime.of(2025, 1, 1, 0, 0)).build();

    @Test
    void publicProject_forMember() {
        ProjectMember ownerMembership = ProjectMember.builder().id(5L).user(owner).project(project)
                .projectRole(ProjectMember.Role.OWNER).build();
        ProjectMember viewer = ProjectMember.builder().id(6L).projectRole(ProjectMember.Role.MANAGER)
                .joinDate(LocalDateTime.of(2025, 2, 1, 0, 0)).build();

        PublicProjectDto dto = projectMapper.toPublicProjectDto(project, ownerMembership, viewer, false);

        assertThat(dto.getId()).isEqualTo(10L);
        assertThat(dto.getTitle()).isEqualTo("Demo");
        assertThat(dto.isMember()).isTrue();
        assertThat(dto.getMemberSince()).isEqualTo(viewer.getJoinDate());
        assertThat(dto.getProjectRole()).isEqualTo(ProjectMember.Role.MANAGER);
        assertThat(dto.getOwner().getUserId()).isEqualTo(1L);
        assertThat(dto.getOwner().getMemberId()).isEqualTo(5L);
        assertThat(dto.getOwner().getEmail()).isEqualTo("ann@x.lt");
    }

    @Test
    void publicProject_forNonMemberWithPendingRequest() {
        ProjectMember ownerMembership = ProjectMember.builder().id(5L).user(owner).build();

        PublicProjectDto dto = projectMapper.toPublicProjectDto(project, ownerMembership, null, true);

        assertThat(dto.isMember()).isFalse();
        assertThat(dto.getMemberSince()).isNull();
        assertThat(dto.getProjectRole()).isNull();
        assertThat(dto.isHasPendingRequest()).isTrue();
    }

    @Test
    void newUser_isRegularUserWithUnverifiedEmailAndLocalProvider() {
        CreateUserInfoDto dto = new CreateUserInfoDto("a@b.lt", "A", "B", "hashed-password");

        User user = userMapper.userInfoDtoToUser(dto);

        assertThat(user.getId()).isNull();
        assertThat(user.getRole()).isEqualTo(Role.USER);
        assertThat(user.isEmailVerified()).isFalse();
        assertThat(user.getAuthProvider()).isEqualTo(AuthProvider.LOCAL);
        assertThat(user.getPassword()).isEqualTo("hashed-password");
        assertThat(user.getNotifications()).isEmpty();
    }

    @Test
    void identity_jsonDoesNotExposePasswordHash() throws Exception {
        UserRoleDto dto = new UserRoleDto(1L, "a@b.lt", "$2a$hash", Role.USER, false);

        String json = new ObjectMapper().writeValueAsString(dto);

        assertThat(json).contains("\"email\":\"a@b.lt\"").contains("\"role\":\"USER\"")
                .contains("\"emailVerified\":false").doesNotContain("password");
    }

    @Test
    void identity_carriesTheVerificationStatusSeparatelyFromTheRole() {
        User verifiedModerator = User.builder().id(4L).email("m@x.lt").role(Role.MODERATOR).emailVerified(true).build();

        UserRoleDto dto = userMapper.userToLoginDto(verifiedModerator);

        assertThat(dto.getRole()).isEqualTo(Role.MODERATOR);
        assertThat(dto.isEmailVerified()).isTrue();
    }

    @Test
    void taskComment_includesAuthorInfoWithoutUserId() {
        Task task = new Task();
        task.setId(3L);
        ProjectMember author = ProjectMember.builder().id(7L).user(owner).build();
        TaskDiscussionMessage message = new TaskDiscussionMessage();
        message.setId(9L);
        message.setTask(task);
        message.setAuthor(author);
        message.setMessage("hi");

        TaskDiscussionMessageDto dto = taskMapper.toTaskDiscussionMessageDto(message);

        assertThat(dto.getTaskId()).isEqualTo(3L);
        assertThat(dto.getAuthorId()).isEqualTo(7L);
        assertThat(dto.getUserInfo().getId()).isNull();
        assertThat(dto.getUserInfo().getEmail()).isEqualTo("ann@x.lt");
    }

    @Test
    void taskWithAssignees_mapsAssignmentsWithMemberEmail() {
        Task task = new Task();
        task.setId(3L);
        task.setProject(project);
        MemberTaskAssignment assignment = new MemberTaskAssignment();
        assignment.setId(11L);
        assignment.setTask(task);
        assignment.setMember(ProjectMember.builder().id(7L).user(owner).build());
        task.setMemberAssignments(Set.of(assignment));

        TaskWithAssigneesDto dto = taskMapper.toTaskWithAssigneesDto(task);

        assertThat(dto.getProjectId()).isEqualTo(10L);
        assertThat(dto.getAssignees()).singleElement().satisfies(a -> {
            assertThat(a.getMemberId()).isEqualTo(7L);
            assertThat(a.getTaskId()).isEqualTo(3L);
            assertThat(a.getEmail()).isEqualTo("ann@x.lt");
        });
    }

    @Test
    void report_withoutEvidences_hasEmptyUrlListAndFullNames() {
        Report report = Report.builder().id(2L).reporter(owner).accused(owner).build();

        ReportInfoDto dto = reportMapper.toReportInfoDto(report, Evidence::getUrl);

        assertThat(dto.getEvidencesUrls()).isEmpty();
        assertThat(dto.getAccused().getName()).isEqualTo("Ann Lee");
    }

    @Test
    void taskDtoJsonStaysTheSame() throws Exception {
        Task task = new Task();
        task.setId(3L);
        task.setTitle("t");
        task.setProject(project);

        String json = new ObjectMapper().registerModule(new JavaTimeModule())
                .writeValueAsString(taskMapper.toTaskDto(task));

        assertThat(json).isEqualTo("{\"id\":3,\"title\":\"t\",\"description\":null,\"status\":null,"
                + "\"priority\":null,\"deadline\":null,\"projectId\":10,\"completedAt\":null}");
    }
}
