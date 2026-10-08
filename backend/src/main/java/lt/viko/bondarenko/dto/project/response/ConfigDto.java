package lt.viko.bondarenko.dto.project.response;

import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@Builder
public class ConfigDto {
    private Long id;
    private Boolean isPublic;
    private Integer maxParticipants;
}
