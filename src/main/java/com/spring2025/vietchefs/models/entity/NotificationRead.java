package com.spring2025.vietchefs.models.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Entity
@Table(name = "notification_reads")
@IdClass(NotificationRead.Key.class)
public class NotificationRead {
    @Id
    @Column(name = "user_id")
    private Long userId;

    @Id
    @Column(name = "notification_id")
    private Long notificationId;

    @Data
    @NoArgsConstructor
    public static class Key implements Serializable {
        private Long userId;
        private Long notificationId;
    }
}
