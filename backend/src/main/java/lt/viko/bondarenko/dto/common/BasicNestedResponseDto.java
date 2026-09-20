package lt.viko.bondarenko.dto.common;

import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@Builder
public class BasicNestedResponseDto<T> {
    private String message;
    private T data;
}