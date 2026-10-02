package lt.viko.bondarenko.service.serviceimpl;

import lt.viko.bondarenko.dto.common.BasicMessageDto;
import lt.viko.bondarenko.dto.notification.response.HasUnreadDto;
import lt.viko.bondarenko.dto.notification.response.NotificationShortDto;
import lt.viko.bondarenko.entity.Notification;
import lt.viko.bondarenko.entity.User;
import lt.viko.bondarenko.exception.EntityNotFoundException;
import lt.viko.bondarenko.exception.ForbiddenException;
import lt.viko.bondarenko.mappper.NotificationMapper;
import lt.viko.bondarenko.repository.NotificationRepository;
import lt.viko.bondarenko.service.NotificationService;
import lt.viko.bondarenko.service.UserService;
import lt.viko.bondarenko.util.PageableFactory;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class NotificationServiceImpl implements NotificationService {

    private static final Sort NEWEST_FIRST = Sort.by("createdAt").descending();

    private final NotificationRepository notificationRepository;
    private final UserService userService;
    private final NotificationMapper notificationMapper;

    @Override
    public Notification createNotification(User user, String title, String message) {
        Notification notification = new Notification();
        notification.setUser(user);
        notification.setTitle(title);
        notification.setMessage(message);
        notification.setCreatedAt(LocalDateTime.now());
        notification.setHasBeenRead(false);

        return notificationRepository.save(notification);
    }

    @Override
    public Page<NotificationShortDto> getAllUserNotifications(Integer page, Integer size) {
        Long loggedInUserId = userService.getLoggedInUserId();
        if (notificationRepository.countAllByUserId(loggedInUserId) == 0)
            return Page.empty();

        Pageable pageable = PageableFactory.of(page, size, NEWEST_FIRST);
        return notificationRepository.findAllByUserId(loggedInUserId, pageable).map(notificationMapper::toShortDto);
    }

    @Override
    public Page<NotificationShortDto> getUserUnreadNotifications(Integer page, Integer size) {
        return getUserNotificationsByReadState(false, page, size);
    }

    @Override
    public Page<NotificationShortDto> getUserReadNotifications(Integer page, Integer size) {
        return getUserNotificationsByReadState(true, page, size);
    }

    @Override
    public NotificationShortDto markAsRead(Long notificationId) {
        Notification notification = findAccessibleNotification(notificationId);
        notification.setHasBeenRead(true);
        return notificationMapper.toShortDto(notificationRepository.save(notification));
    }

    @Override
    public HasUnreadDto userHasUnreadNotifications() {
        return new HasUnreadDto(
                notificationRepository.existsByUserIdAndHasBeenRead(userService.getLoggedInUserId(), false));
    }

    @Override
    public BasicMessageDto deleteNotification(Long notificationId) {
        notificationRepository.delete(findAccessibleNotification(notificationId));
        return new BasicMessageDto("Notification with the id of " + notificationId + " has been succefully deleted.");
    }

    private Page<NotificationShortDto> getUserNotificationsByReadState(boolean hasBeenRead, Integer page,
            Integer size) {
        Long loggedInUserId = userService.getLoggedInUserId();
        if (notificationRepository.countAllByUserIdAndHasBeenRead(loggedInUserId, hasBeenRead) == 0)
            return Page.empty();

        Pageable pageable = PageableFactory.of(page, size, NEWEST_FIRST);
        return notificationRepository.findAllByUserIdAndHasBeenRead(loggedInUserId, hasBeenRead, pageable)
                .map(notificationMapper::toShortDto);
    }

    /** Regular users may only manage their own notifications; other roles may manage any. */
    private Notification findAccessibleNotification(Long notificationId) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new EntityNotFoundException("Notification not found"));

        boolean isOwnNotification = Objects.equals(userService.getLoggedInUserId(), notification.getUser().getId());
        if (!isOwnNotification && userService.hasRole("ROLE_USER"))
            throw new ForbiddenException("Users can only manage their own notifications");

        return notification;
    }
}
