package lt.viko.bondarenko.dto.project.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class WeeklyCompletionDto {
    /** The Monday the week starts on. */
    private LocalDate weekStart;
    private long completedTasks;
}
