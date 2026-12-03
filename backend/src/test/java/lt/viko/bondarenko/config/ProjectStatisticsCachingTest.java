package lt.viko.bondarenko.config;

import lt.viko.bondarenko.dto.project.response.ProjectStatisticsDto;
import lt.viko.bondarenko.dto.project.response.WeeklyCompletionDto;
import lt.viko.bondarenko.dto.task.response.MemberTaskAssignmentDto;
import lt.viko.bondarenko.dto.task.response.TaskWithAssigneesDto;
import lt.viko.bondarenko.entity.Project;
import lt.viko.bondarenko.entity.Task;
import lt.viko.bondarenko.enums.TaskPriority;
import lt.viko.bondarenko.enums.TaskStatus;
import lt.viko.bondarenko.exception.ForbiddenException;
import lt.viko.bondarenko.mappper.ProjectStatisticsMapperImpl;
import lt.viko.bondarenko.mappper.TaskMapperImpl;
import lt.viko.bondarenko.repository.ProjectMemberRepository;
import lt.viko.bondarenko.repository.ProjectRepository;
import lt.viko.bondarenko.repository.TaskRepository;
import lt.viko.bondarenko.service.ProjectStatisticsService;
import lt.viko.bondarenko.service.UserService;
import lt.viko.bondarenko.service.serviceimpl.ProjectStatisticsCalculator;
import lt.viko.bondarenko.service.serviceimpl.ProjectStatisticsServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.CacheManager;
import org.springframework.cache.concurrent.ConcurrentMapCache;
import org.springframework.cache.support.SimpleCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.core.convert.ConversionService;
import org.springframework.boot.convert.ApplicationConversionService;
import org.springframework.data.domain.Page;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Runs the real caching annotations and {@link CacheConfig}, with an in-memory cache standing in for Redis
 * (the Redis serialization is covered by {@code statisticsSerializer_roundTrips...}).
 */
@SpringJUnitConfig(ProjectStatisticsCachingTest.TestConfig.class)
class ProjectStatisticsCachingTest {

    private static final Long PROJECT_ID = 10L;
    private static final Long USER_ID = 500L;

    /** Lets a test make the "Redis" cache fail. */
    static final AtomicBoolean redisDown = new AtomicBoolean();

    @Configuration
    @Import({ CacheConfig.class, ProjectStatisticsServiceImpl.class, ProjectStatisticsCalculator.class,
            TaskMapperImpl.class, ProjectStatisticsMapperImpl.class })
    static class TestConfig {
        /** Spring Boot's conversions (e.g. "5m" to a Duration), as in the running application. */
        @Bean
        static ConversionService conversionService() {
            return new ApplicationConversionService();
        }

        @Bean
        CacheManager cacheManager() {
            SimpleCacheManager manager = new SimpleCacheManager();
            manager.setCaches(List.of(new ConcurrentMapCache(CacheConfig.PROJECT_STATISTICS) {
                @Override
                public ValueWrapper get(Object key) {
                    if (redisDown.get())
                        throw new RedisConnectionFailureException("Redis is down");
                    return super.get(key);
                }

                @Override
                public void put(Object key, Object value) {
                    if (redisDown.get())
                        throw new RedisConnectionFailureException("Redis is down");
                    super.put(key, value);
                }
            }));
            return manager;
        }
    }

    @MockitoBean
    private TaskRepository taskRepository;
    @MockitoBean
    private ProjectRepository projectRepository;
    @MockitoBean
    private ProjectMemberRepository projectMemberRepository;
    @MockitoBean
    private UserService userService;

    @Autowired
    private ProjectStatisticsService statisticsService;
    @Autowired
    private CacheManager cacheManager;

    @BeforeEach
    void setUp() {
        redisDown.set(false);
        cacheManager.getCache(CacheConfig.PROJECT_STATISTICS).clear();
        when(projectRepository.existsById(PROJECT_ID)).thenReturn(true);
        when(userService.getLoggedInUserId()).thenReturn(USER_ID);
        when(projectMemberRepository.existsByUserIdAndProjectId(USER_ID, PROJECT_ID)).thenReturn(true);
        when(projectMemberRepository.findByProjectId(eq(PROJECT_ID), any())).thenReturn(Page.empty());
        Task task = new Task();
        task.setId(1L);
        task.setTitle("Only task");
        task.setStatus(TaskStatus.TODO);
        task.setProject(Project.builder().id(PROJECT_ID).build());
        when(taskRepository.findWithAssigneesAndLabelsByProjectId(PROJECT_ID)).thenReturn(List.of(task));
    }

    @Test
    void secondRequest_isServedFromTheCache() {
        ProjectStatisticsDto first = statisticsService.getStatistics(PROJECT_ID);
        ProjectStatisticsDto second = statisticsService.getStatistics(PROJECT_ID);

        assertThat(second.getTotalTasks()).isEqualTo(1);
        assertThat(second).isSameAs(first);
        verify(taskRepository, times(1)).findWithAssigneesAndLabelsByProjectId(PROJECT_ID);
    }

    @Test
    void membershipIsStillChecked_whenTheStatisticsAreCached() {
        statisticsService.getStatistics(PROJECT_ID);
        when(projectMemberRepository.existsByUserIdAndProjectId(USER_ID, PROJECT_ID)).thenReturn(false);

        assertThatThrownBy(() -> statisticsService.getStatistics(PROJECT_ID)).isInstanceOf(ForbiddenException.class);
    }

    @Test
    void eviction_makesTheNextRequestRecalculate() {
        statisticsService.getStatistics(PROJECT_ID);

        statisticsService.evictStatistics(PROJECT_ID);
        statisticsService.getStatistics(PROJECT_ID);

        verify(taskRepository, times(2)).findWithAssigneesAndLabelsByProjectId(PROJECT_ID);
    }

    @Test
    void whenRedisIsDown_statisticsAreCalculatedWithoutTheCache() {
        redisDown.set(true);

        assertThat(statisticsService.getStatistics(PROJECT_ID).getTotalTasks()).isEqualTo(1);
        assertThat(statisticsService.getStatistics(PROJECT_ID).getTotalTasks()).isEqualTo(1);
        verify(taskRepository, times(2)).findWithAssigneesAndLabelsByProjectId(PROJECT_ID);
    }

    @Test
    void statisticsSerializer_roundTripsEveryField() {
        MemberTaskAssignmentDto assignee = new MemberTaskAssignmentDto();
        assignee.setMemberId(3L);
        assignee.setFirstName("Ann");
        TaskWithAssigneesDto task = new TaskWithAssigneesDto(Set.of(assignee));
        task.setId(7L);
        task.setTitle("Ship it");
        task.setStatus(TaskStatus.DONE);
        task.setPriority(TaskPriority.HIGH);
        task.setCompletedAt(LocalDateTime.of(2026, 12, 1, 9, 30));
        Map<TaskStatus, Long> byStatus = new EnumMap<>(TaskStatus.class);
        byStatus.put(TaskStatus.DONE, 1L);
        ProjectStatisticsDto stats = ProjectStatisticsDto.builder()
                .projectId(PROJECT_ID)
                .generatedAt(LocalDateTime.of(2026, 12, 3, 12, 0))
                .totalTasks(1)
                .doneTasks(1)
                .completionPercent(100)
                .tasksByStatus(byStatus)
                .openTasksByPriority(Map.of("HIGH", 0L))
                .completedPerWeek(List.of(new WeeklyCompletionDto(LocalDate.of(2026, 11, 30), 1)))
                .members(List.of())
                .labels(List.of())
                .recentlyCompleted(List.of(task))
                .overdue(List.of())
                .build();
        var serializer = CacheConfig.statisticsSerializer();

        ProjectStatisticsDto restored = serializer.deserialize(serializer.serialize(stats));

        assertThat(restored).usingRecursiveComparison().isEqualTo(stats);
        assertThat(restored.getTasksByStatus()).containsEntry(TaskStatus.DONE, 1L);
        assertThat(new String(serializer.serialize(stats))).contains("\"generatedAt\":\"2026-12-03T12:00:00\"")
                .doesNotContain("@class");
    }

    @Test
    void statisticsSerializer_ignoresFieldsItDoesNotKnow() {
        var serializer = CacheConfig.statisticsSerializer();

        ProjectStatisticsDto restored = serializer
                .deserialize("{\"projectId\":10,\"totalTasks\":4,\"fieldFromANewerVersion\":true}".getBytes());

        assertThat(restored.getTotalTasks()).isEqualTo(4);
    }
}
