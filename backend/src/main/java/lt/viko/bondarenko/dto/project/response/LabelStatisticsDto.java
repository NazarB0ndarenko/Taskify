package lt.viko.bondarenko.dto.project.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class LabelStatisticsDto {
    private Long labelId;
    private String title;
    private String color;
    private long totalTasks;
    private long doneTasks;
}
