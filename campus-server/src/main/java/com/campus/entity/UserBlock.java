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
 * 用户黑名单关系：userId 拉黑了 blockedUserId。
 * 拉黑后：对方不能向自己发起/发送私信；自己浏览动态时不会看到对方发布的动态。
 */
@Entity
@Table(name = "user_blocks",
        uniqueConstraints = @UniqueConstraint(name = "uk_user_blocks_user_blocked",
                columnNames = {"user_id", "blocked_user_id"}),
        indexes = {
                @Index(name = "idx_user_blocks_user", columnList = "user_id"),
                @Index(name = "idx_user_blocks_blocked", columnList = "blocked_user_id")
        })
@Getter
@Setter
@NoArgsConstructor
public class UserBlock {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 发起拉黑的用户 */
    @Column(name = "user_id", nullable = false)
    private Long userId;

    /** 被拉黑的用户 */
    @Column(name = "blocked_user_id", nullable = false)
    private Long blockedUserId;

    @Column(name = "create_time")
    private LocalDateTime createTime;
}
