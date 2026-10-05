package lt.viko.bondarenko.dto.notification.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
@Builder
public class HasUnreadDto {
    private Boolean hasUnreadMessages;

    public boolean getHasUnread() {
    return hasUnreadMessages;
    }
}
