package lt.viko.bondarenko.mappper;

import lt.viko.bondarenko.dto.notification.response.NotificationShortDto;
import lt.viko.bondarenko.entity.Notification;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface NotificationMapper {

    NotificationShortDto toShortDto(Notification notification);
}
