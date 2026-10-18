package lt.viko.bondarenko.dto.project.response;

import lt.viko.bondarenko.dto.user.response.UserShortDto;

import java.time.LocalDateTime;
import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class UserInteractionDto {
    private Long id;
    private UserShortDto user;
    private LocalDateTime initAt;
}