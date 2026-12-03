package lt.viko.bondarenko.service.serviceimpl;

import lt.viko.bondarenko.config.CacheConfig;
import lt.viko.bondarenko.dto.project.response.ProjectStatisticsDto;
import lt.viko.bondarenko.exception.EntityNotFoundException;
import lt.viko.bondarenko.exception.ForbiddenException;
import lt.viko.bondarenko.repository.ProjectMemberRepository;
import lt.viko.bondarenko.repository.ProjectRepository;
import lt.viko.bondarenko.service.ProjectStatisticsService;
import lt.viko.bondarenko.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProjectStatisticsServiceImpl implements ProjectStatisticsService {

    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final UserService userService;
    private final ProjectStatisticsCalculator calculator;
    private final CacheManager cacheManager;

    @Override
    public ProjectStatisticsDto getStatistics(Long projectId) {
        // checked on every request: the cached statistics are shared by all members of the project
        if (!projectRepository.existsById(projectId))
            throw new EntityNotFoundException("Project not found with ID: " + projectId);
        if (!projectMemberRepository.existsByUserIdAndProjectId(userService.getLoggedInUserId(), projectId))
            throw new ForbiddenException("Permission denied. User is not a member of this project.");

        return calculator.calculate(projectId);
    }

    /**
     * Runs after the surrounding transaction commits (or at once without one), so a request in between cannot
     * cache the old figures again. A Redis failure is only logged: the entry still expires after its TTL.
     */
    @Override
    public void evictStatistics(Long projectId) {
        if (projectId == null)
            return;
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    evictNow(projectId);
                }
            });
        } else {
            evictNow(projectId);
        }
    }

    private void evictNow(Long projectId) {
        try {
            Cache cache = cacheManager.getCache(CacheConfig.PROJECT_STATISTICS);
            if (cache != null)
                cache.evict(projectId);
        } catch (RuntimeException e) {
            log.warn("Could not evict cached statistics of project {}: {}", projectId, e.getMessage());
        }
    }
}
