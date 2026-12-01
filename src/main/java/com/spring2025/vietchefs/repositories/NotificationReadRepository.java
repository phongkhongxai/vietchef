package com.spring2025.vietchefs.repositories;

import com.spring2025.vietchefs.models.entity.NotificationRead;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface NotificationReadRepository extends JpaRepository<NotificationRead, NotificationRead.Key> {
    String INSERT_VISIBLE_ANNOUNCEMENTS = """
            INSERT INTO notification_reads (user_id, notification_id)
            SELECT :userId, n.id
            FROM notifications n
            WHERE n.user_id IS NULL AND n.noti_type = 'ANNOUNCEMENT'
              AND (:registeredAt IS NULL OR n.created_at >= :registeredAt)
            """;

    String IGNORE_DUPLICATE = """
             ORDER BY n.id
             ON DUPLICATE KEY UPDATE notification_id = notification_reads.notification_id
            """;

    @Query("""
            SELECT r.notificationId FROM NotificationRead r
            WHERE r.userId = :userId AND r.notificationId IN :ids
            """)
    List<Long> findReadIds(@Param("userId") Long userId, @Param("ids") Collection<Long> ids);

    @Modifying
    @Query(value = INSERT_VISIBLE_ANNOUNCEMENTS + " AND n.id IN (:ids) " + IGNORE_DUPLICATE, nativeQuery = true)
    void markReadByIds(@Param("userId") Long userId, @Param("registeredAt") LocalDateTime registeredAt,
                       @Param("ids") List<Long> ids);

    @Modifying
    @Query(value = INSERT_VISIBLE_ANNOUNCEMENTS + IGNORE_DUPLICATE, nativeQuery = true)
    void markAllRead(@Param("userId") Long userId, @Param("registeredAt") LocalDateTime registeredAt);
}
