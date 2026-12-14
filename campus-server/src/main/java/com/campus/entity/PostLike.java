package com.campus.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 点赞记录（动态与评论共用一张表，targetType 区分）。
 */
@Entity
@Table(name = "likes",
        uniqueConstraints = @UniqueConstraint(name = "uk_likes_target_user",
                columnNames = {"target_type", "target_id", "user_id"}),
        indexes = @Index(name = "idx_likes_target", columnList = "target_type, target_id"))
@Getter
@Setter
@NoArgsConstructor
public class PostLike {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    /** post / comment */
    @Column(name = "target_type", nullable = false, length = 16)
    private String targetType;

    @Column(name = "target_id", nullable = false)
    private Long targetId;

    @Column(name = "create_time")
    private LocalDateTime createTime;
}
