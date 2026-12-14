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
 * 私信会话（userA 恒小于 userB，保证同一对用户只有一个会话）。
 */
@Entity
@Table(name = "conversations",
        uniqueConstraints = @UniqueConstraint(name = "uk_conversations_pair", columnNames = {"user_a", "user_b"}),
        indexes = @Index(name = "idx_conversations_last_time", columnList = "last_time"))
@Getter
@Setter
@NoArgsConstructor
public class Conversation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_a", nullable = false)
    private Long userA;

    @Column(name = "user_b", nullable = false)
    private Long userB;

    @Column(name = "last_message", length = 1000)
    private String lastMessage;

    @Column(name = "last_time")
    private LocalDateTime lastTime;

    @Column(name = "unread_a", nullable = false)
    private Integer unreadA = 0;

    @Column(name = "unread_b", nullable = false)
    private Integer unreadB = 0;
}
