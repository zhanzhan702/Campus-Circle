package com.campus.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 系统 / 活动 / 社交 / 管理员通知。
 */
@Entity
@Table(name = "notifications", indexes = {
        @Index(name = "idx_notifications_user_time", columnList = "user_id, create_time"),
        @Index(name = "idx_notifications_user_read", columnList = "user_id, is_read")
})
@Getter
@Setter
@NoArgsConstructor
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    /** system / activity / social / admin */
    @Column(length = 16)
    private String type = "system";

    @Column(length = 200)
    private String title;

    @Column(length = 1000)
    private String content;

    /** post / activity / announcement */
    @Column(name = "ref_type", length = 16)
    private String refType;

    @Column(name = "ref_id")
    private Long refId;

    @Column(name = "is_read", nullable = false)
    private Boolean readFlag = false;

    @Column(name = "create_time")
    private LocalDateTime createTime;
}
