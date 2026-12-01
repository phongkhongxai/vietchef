package com.spring2025.vietchefs.services.impl;

import com.google.firebase.FirebaseApp;
import com.google.firebase.messaging.*;
import com.spring2025.vietchefs.models.entity.Notification;
import com.spring2025.vietchefs.models.entity.User;
import com.spring2025.vietchefs.models.exception.VchefApiException;
import com.spring2025.vietchefs.models.payload.dto.NotificationDto;
import com.spring2025.vietchefs.models.payload.requestModel.BroadcastNotificationRequest;
import com.spring2025.vietchefs.models.payload.requestModel.NotificationRequest;
import com.spring2025.vietchefs.models.payload.responseModel.NotificationCountResponse;
import com.spring2025.vietchefs.models.payload.responseModel.NotificationsResponse;
import com.spring2025.vietchefs.repositories.NotificationRepository;
import com.spring2025.vietchefs.repositories.NotificationReadRepository;
import com.spring2025.vietchefs.repositories.UserRepository;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.*;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Slf4j
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class NotificationService {
     RestTemplate restTemplate;
     NotificationRepository notificationRepository;
     UserRepository userRepository;
     ModelMapper modelMapper;
     SimpMessagingTemplate messagingTemplate;
     ApplicationEventPublisher events;
     NotificationReadRepository notificationReads;

    @Transactional(readOnly = true)
    public NotificationsResponse getALlNotificationsOfUser(Long userId, int pageNo, int pageSize, String sortBy, String sortDir){
        Sort sort = sortDir.equalsIgnoreCase(Sort.Direction.ASC.name()) ? Sort.by(sortBy).ascending()
                : Sort.by(sortBy).descending();

        Pageable pageable = PageRequest.of(pageNo, pageSize, sort.and(Sort.by(Sort.Direction.DESC, "id")));
        User user = requireUser(userId);
        Page<Notification> notifications = notificationRepository.findInboxNotifications(
                userId, canReadAnnouncements(user), user.getCreatedAt(), pageable);
        List<Long> announcementIds = notifications.getContent().stream()
                .filter(notification -> notification.getUserId() == null)
                .map(Notification::getId)
                .toList();
        Set<Long> readAnnouncements = announcementIds.isEmpty() ? Set.of()
                : new HashSet<>(notificationReads.findReadIds(userId, announcementIds));
        List<NotificationDto> content = notifications.map(notification -> {
            NotificationDto dto = modelMapper.map(notification, NotificationDto.class);
            if (notification.getUserId() == null) {
                dto.setRead(readAnnouncements.contains(notification.getId()));
            }
            return dto;
        }).getContent();

        NotificationsResponse templatesResponse = new NotificationsResponse();
        templatesResponse.setContent(content);
        templatesResponse.setPageNo(notifications.getNumber());
        templatesResponse.setPageSize(notifications.getSize());
        templatesResponse.setTotalElements(notifications.getTotalElements());
        templatesResponse.setTotalPages(notifications.getTotalPages());
        templatesResponse.setLast(notifications.isLast());
        return templatesResponse;
    }
    @Transactional(readOnly = true)
    public NotificationCountResponse countUnreadNotifications(Long userId) {
        User user = requireUser(userId);
        int inboxUnread = notificationRepository.countUnreadInbox(userId, canReadAnnouncements(user), user.getCreatedAt());
        int chatUnread = notificationRepository.countByUserIdAndIsReadFalseAndNotiType(userId, "CHAT_NOTIFY");

        NotificationCountResponse response = new NotificationCountResponse();
        response.setAllNoti(inboxUnread + chatUnread);
        response.setChatNoti(chatUnread);
        response.setNotiNotChat(inboxUnread);
        return response;
    }

    public List<NotificationDto> getChatNotificationsOfUser(Long userId) {
        requireUser(userId);
        List<Notification> notifications = notificationRepository.findByUserIdAndNotiType(userId, "CHAT_NOTIFY");
        List<NotificationDto> notificationDtos = notifications.stream()
                .map(notification -> modelMapper.map(notification, NotificationDto.class))
                .collect(Collectors.toList());

        return notificationDtos;
    }
    public void sendPushNotificationExpo(NotificationRequest request) {
        Long userId = request.getUserId();
        String title = request.getTitle();
        String body = request.getBody();
        // Lấy user
        Optional<User> optionalUser = userRepository.findById(userId);
        if (optionalUser.isEmpty()) {
            System.out.println("User not found, skipping notification for userId: " + userId);
            return;
        }

        User user = optionalUser.get();
        saveInAppNotification(user, request);

        String expoToken = user.getExpoToken();
        if (expoToken == null || expoToken.isEmpty()) {
            System.out.println("Expo token not found for user " + userId);
            return;
        }

        // Gửi đến Expo
        String url = "https://exp.host/--/api/v2/push/send";
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        Map<String, Object> data = new HashMap<>();
        data.put("screen", request.getScreen());

        if (request.getBookingId() != null) {
            data.put("bookingId", request.getBookingId());
        }
        if (request.getBookingDetailId() != null) {
            data.put("bookingDetailId", request.getBookingDetailId());
        }
        Map<String, Object> message = Map.of(
                "to", expoToken,
                "sound", "default",
                "title", title,
                "body", body,
                "data", data
        );
        HttpEntity<Map<String, Object>> httpRequest = new HttpEntity<>(message, headers);
        ResponseEntity<String> response = restTemplate.postForEntity(url, httpRequest, String.class);
        //System.out.println("Expo Response: " + response.getBody());

    }
    public void sendPushNotification(NotificationRequest request) {
        Long userId = request.getUserId();

        Optional<User> optionalUser = userRepository.findById(userId);
        if (optionalUser.isEmpty()) {
            System.out.println("User not found for userId: " + userId);
            return;
        }

        User user = optionalUser.get();
        saveInAppNotification(user, request);
        sendFirebasePush(user.getExpoToken(), request);
    }

    private void sendFirebasePush(String fcmToken, NotificationRequest request) {
        if (fcmToken == null || fcmToken.isBlank() || FirebaseApp.getApps().isEmpty()) {
            return;
        }
        com.google.firebase.messaging.Notification firebaseNotification = com.google.firebase.messaging.Notification.builder()
                .setTitle(request.getTitle())
                .setBody(request.getBody())
                .build();

        // Prepare data payload
        Map<String, String> data = new HashMap<>();
        if (request.getScreen() != null) {
            data.put("screen", request.getScreen());
        }
        if (request.getBookingId() != null) {
            data.put("bookingId", String.valueOf(request.getBookingId()));
        }
        if (request.getBookingDetailId() != null) {
            data.put("bookingDetailId", String.valueOf(request.getBookingDetailId()));
        }
        // Build message to send
        Message message = Message.builder()
                .setToken(fcmToken)
                .setNotification(firebaseNotification)
                .putAllData(data)
                .setAndroidConfig(AndroidConfig.builder()
                        .setNotification(AndroidNotification.builder()
                                .setSound("default")
                                .build())
                        .build())
                .setApnsConfig(ApnsConfig.builder()
                        .setAps(Aps.builder()
                                .setSound("default")
                                .build())
                        .build())
                .build();
        try {
            FirebaseMessaging.getInstance().send(message);
        } catch (Exception e) {
            log.warn("Could not deliver Firebase notification ({})", e.getClass().getSimpleName());
        }
    }

    @Transactional
    public int sendToAppUsers(BroadcastNotificationRequest request) {
        var recipients = userRepository.findActiveAppNotificationRecipients();
        if (recipients.isEmpty()) return 0;

        var announcement = NotificationRequest.builder()
                .title(request.title().strip())
                .body(request.body().strip())
                .notiType("ANNOUNCEMENT")
                .build();
        Notification saved = notificationRepository.save(createNotification(null, announcement));
        List<BroadcastRecipient> deliveries = recipients.stream()
                .map(recipient -> new BroadcastRecipient(recipient.getUsername(), recipient.getPushToken()))
                .toList();
        events.publishEvent(new BroadcastSaved(announcement, saved, deliveries));
        return deliveries.size();
    }

    @Async
    @TransactionalEventListener
    public void deliverBroadcast(BroadcastSaved event) {
        event.recipients().forEach(recipient -> broadcastInApp(recipient.username(), event.notification()));
        event.recipients().stream()
                .map(BroadcastRecipient::pushToken)
                .filter(token -> token != null && !token.isBlank())
                .distinct()
                .forEach(token -> sendFirebasePush(token, event.announcement()));
    }

    public record BroadcastSaved(NotificationRequest announcement, Notification notification, List<BroadcastRecipient> recipients) {}
    public record BroadcastRecipient(String username, String pushToken) {}

    private Notification createNotification(Long userId, NotificationRequest request) {
        Notification notification = new Notification();
        notification.setUserId(userId);
        notification.setTitle(request.getTitle());
        notification.setMessage(request.getBody());
        notification.setScreen(request.getScreen());
        notification.setBookingId(request.getBookingId());
        notification.setBookingDetailId(request.getBookingDetailId());
        notification.setNotiType(request.getNotiType());
        return notification;
    }

    private void saveInAppNotification(User user, NotificationRequest request) {
        Notification saved = notificationRepository.save(createNotification(user.getId(), request));
        Runnable broadcast = () -> broadcastInApp(user.getUsername(), saved);
        if (TransactionSynchronizationManager.isActualTransactionActive()
                && TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    broadcast.run();
                }
            });
        } else {
            broadcast.run();
        }
    }

    private void broadcastInApp(String username, Notification notification) {
        try {
            messagingTemplate.convertAndSendToUser(username, "/queue/notifications", notification);
        } catch (RuntimeException ex) {
            log.warn("Could not broadcast notification {}", notification.getId(), ex);
        }
    }

    @Transactional
    public void markAsReadByIds(Long userId, List<Long> ids) {
        if (ids.isEmpty()) return;
        User user = requireUser(userId);
        notificationRepository.markReadByUserAndIds(userId, ids);
        if (canReadAnnouncements(user)) {
            notificationReads.markReadByIds(userId, user.getCreatedAt(), ids);
        }
    }

    @Transactional
    public void markAllAsReadByUser(Long userId) {
        User user = requireUser(userId);
        notificationRepository.markPersonalInboxRead(userId);
        if (canReadAnnouncements(user)) {
            notificationReads.markAllRead(userId, user.getCreatedAt());
        }
    }

    public void markAllChatAsReadByUser(Long userId) {
        List<Notification> notifications = notificationRepository.findByUserIdAndIsReadFalseAndNotiType(userId, "CHAT_NOTIFY");
        for (Notification n : notifications) {
            n.setRead(true);
        }
        notificationRepository.saveAll(notifications);
    }

    private User requireUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new VchefApiException(HttpStatus.NOT_FOUND, "User not found."));
    }

    private boolean canReadAnnouncements(User user) {
        return !user.isBanned() && !user.isDelete() && user.getRole() != null
                && ("CUSTOMER".equals(user.getRole().getRoleName()) || "CHEF".equals(user.getRole().getRoleName()));
    }
}

