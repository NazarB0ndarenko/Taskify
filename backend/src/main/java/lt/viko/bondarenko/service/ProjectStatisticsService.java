package lt.viko.bondarenko.service;

import lt.viko.bondarenko.dto.project.response.ProjectStatisticsDto;

public interface ProjectStatisticsService {

    /** Progress statistics of a project; any member of the project may see them. Served from a cache. */
    ProjectStatisticsDto getStatistics(Long projectId);

    /** Drops the project's cached statistics once the current transaction commits; call it after any task or membership change. */
    void evictStatistics(Long projectId);
}
