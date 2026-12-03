package lt.viko.bondarenko.service.serviceimpl;

import lt.viko.bondarenko.config.CacheConfig;
import lt.viko.bondarenko.dto.project.response.ProjectStatisticsDto;
import lt.viko.bondarenko.exception.EntityNotFoundException;
import lt.viko.bondarenko.exception.ForbiddenException;
import lt.viko.bondarenko.repository.ProjectMemberRepository;
import lt.viko.bondarenko.repository.ProjectRepository;
import lt.viko.bondarenko.service.UserService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProjectStatisticsServiceImplTest {

    private static final Long USER_ID = 500L;
    private static final Long PROJECT_ID = 10L;

    @Mock
    private ProjectRepository projectRepository;
    @Mock
    private ProjectMemberRepository projectMemberRepository;
    @Mock
    private UserService userService;
    @Mock
    private ProjectStatisticsCalculator calculator;
    @Mock
    private CacheManager cacheManager;
    @Mock
    private Cache cache;

    @InjectMocks
    private ProjectStatisticsServiceImpl statisticsService;

    @AfterEach
    void clearTransactionSynchronization() {
        if (TransactionSynchronizationManager.isSynchronizationActive())
            TransactionSynchronizationManager.clearSynchronization();
    }

    @Test
    void getStatistics_returnsTheCalculatedStatisticsToMembers() {
        ProjectStatisticsDto stats = ProjectStatisticsDto.builder().projectId(PROJECT_ID).build();
        when(projectRepository.existsById(PROJECT_ID)).thenReturn(true);
        when(userService.getLoggedInUserId()).thenReturn(USER_ID);
        when(projectMemberRepository.existsByUserIdAndProjectId(USER_ID, PROJECT_ID)).thenReturn(true);
        when(calculator.calculate(PROJECT_ID)).thenReturn(stats);

        assertThat(statisticsService.getStatistics(PROJECT_ID)).isSameAs(stats);
    }

    @Test
    void getStatistics_forbiddenForNonMembers() {
        when(projectRepository.existsById(PROJECT_ID)).thenReturn(true);
        when(userService.getLoggedInUserId()).thenReturn(USER_ID);
        when(projectMemberRepository.existsByUserIdAndProjectId(USER_ID, PROJECT_ID)).thenReturn(false);

        assertThatThrownBy(() -> statisticsService.getStatistics(PROJECT_ID)).isInstanceOf(ForbiddenException.class);
        verify(calculator, never()).calculate(any());
    }

    @Test
    void getStatistics_ofAMissingProject_isNotFound() {
        when(projectRepository.existsById(PROJECT_ID)).thenReturn(false);

        assertThatThrownBy(() -> statisticsService.getStatistics(PROJECT_ID))
                .isInstanceOf(EntityNotFoundException.class);
        verify(calculator, never()).calculate(any());
    }

    @Test
    void evictStatistics_withoutATransaction_evictsAtOnce() {
        when(cacheManager.getCache(CacheConfig.PROJECT_STATISTICS)).thenReturn(cache);

        statisticsService.evictStatistics(PROJECT_ID);

        verify(cache).evict(PROJECT_ID);
    }

    @Test
    void evictStatistics_insideATransaction_waitsForTheCommit() {
        TransactionSynchronizationManager.initSynchronization();
        when(cacheManager.getCache(CacheConfig.PROJECT_STATISTICS)).thenReturn(cache);

        statisticsService.evictStatistics(PROJECT_ID);
        verify(cache, never()).evict(any());

        TransactionSynchronizationManager.getSynchronizations().forEach(TransactionSynchronization::afterCommit);
        verify(cache).evict(PROJECT_ID);
    }

    @Test
    void evictStatistics_whenRedisIsDown_onlyLogs() {
        when(cacheManager.getCache(CacheConfig.PROJECT_STATISTICS)).thenReturn(cache);
        doThrow(new RedisConnectionFailureException("down")).when(cache).evict(PROJECT_ID);

        assertThatCode(() -> statisticsService.evictStatistics(PROJECT_ID)).doesNotThrowAnyException();
    }
}
