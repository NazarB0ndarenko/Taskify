package lt.viko.bondarenko.dto.task.response;

import lt.viko.bondarenko.enums.TaskPriority;
import lt.viko.bondarenko.enums.TaskStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class TaskWithLabelsDto {
    private Long id;
    private String title;
    private String description;
    private TaskStatus status;
    private TaskPriority priority;
    private List<TaskLabelDto> labels;
}
