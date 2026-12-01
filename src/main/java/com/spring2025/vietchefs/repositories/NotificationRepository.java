package com.spring2025.vietchefs.repositories;

import com.spring2025.vietchefs.models.entity.Notification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    String VISIBLE_ANNOUNCEMENT = """
            (:includeAnnouncements = true AND n.userId IS NULL AND n.notiType = 'ANNOUNCEMENT'
             AND (:registeredAt IS NULL OR n.createdAt >= :registeredAt))
            """;

    List<Notification> findByUserIdOrderByCreatedAtDesc(Long userId);
    Page<Notification> findByUserIdOrderByCreatedAtDesc(Long userId, Pageable pageable);
    @Modifying
    @Query("""
            UPDATE Notification n SET n.isRead = true
            WHERE n.userId = :userId AND n.isRead = false AND (n.notiType <> 'CHAT_NOTIFY' OR n.notiType IS NULL)
            """)
    void markPersonalInboxRead(@Param("userId") Long userId);

    List<Notification> findByUserIdAndIsReadFalseAndNotiType(Long userId, String notiType);
    @Query("SELECT n FROM Notification n WHERE (n.notiType <> 'CHAT_NOTIFY' OR n.notiType IS NULL) "
            + "AND (n.userId = :userId OR " + VISIBLE_ANNOUNCEMENT + ")")
    Page<Notification> findInboxNotifications(@Param("userId") Long userId,
                                               @Param("includeAnnouncements") boolean includeAnnouncements,
                                               @Param("registeredAt") LocalDateTime registeredAt, Pageable pageable);

    @Query("""
            SELECT COUNT(n) FROM Notification n
            WHERE (n.notiType <> 'CHAT_NOTIFY' OR n.notiType IS NULL)
              AND ((n.userId = :userId AND n.isRead = false) OR (
            """ + VISIBLE_ANNOUNCEMENT + """
               AND NOT EXISTS (SELECT r.notificationId FROM NotificationRead r
                               WHERE r.notificationId = n.id AND r.userId = :userId)
              ))
            """)
    int countUnreadInbox(@Param("userId") Long userId, @Param("includeAnnouncements") boolean includeAnnouncements,
                         @Param("registeredAt") LocalDateTime registeredAt);

    @Modifying
    @Query("UPDATE Notification n SET n.isRead = true WHERE n.userId = :userId AND n.id IN :ids AND n.isRead = false")
    void markReadByUserAndIds(@Param("userId") Long userId, @Param("ids") List<Long> ids);

    List<Notification> findByUserIdAndNotiType(Long userId, String notiType);
    int countByUserIdAndIsReadFalseAndNotiType(Long userId, String notiType);




}
