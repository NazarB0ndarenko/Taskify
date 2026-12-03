package lt.viko.bondarenko.service;

import lt.viko.bondarenko.dto.project.response.ProjectStatisticsDto;

public interface ProjectStatisticsService {

    /** Progress statistics of a project; any member of the project may see them. */
    ProjectStatisticsDto getStatistics(Long projectId);
}
