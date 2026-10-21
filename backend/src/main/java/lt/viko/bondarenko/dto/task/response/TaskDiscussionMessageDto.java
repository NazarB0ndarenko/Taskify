package lt.viko.bondarenko.dto.task.response;

import lt.viko.bondarenko.dto.user.response.UserShortDto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class TaskDiscussionMessageDto {
    private Long id;
    private Long taskId;
    private Long authorId;
    private UserShortDto userInfo;
    private String message;
    private LocalDateTime postedAt;
}
