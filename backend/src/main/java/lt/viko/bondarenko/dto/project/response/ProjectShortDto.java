package lt.viko.bondarenko.dto.project.response;

import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@Builder
public class ProjectShortDto {
    private Long id;
    private String title;
}
