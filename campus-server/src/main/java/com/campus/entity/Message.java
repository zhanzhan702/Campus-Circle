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
 * 私信消息。
 */
@Entity
@Table(name = "messages", indexes = {
        @Index(name = "idx_messages_conversation", columnList = "conversation_id, create_time"),
        @Index(name = "idx_messages_to_read", columnList = "to_user_id, is_read")
})
@Getter
@Setter
@NoArgsConstructor
public class Message {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "conversation_id", nullable = false)
    private Long conversationId;

    @Column(name = "from_user_id", nullable = false)
    private Long fromUserId;

    @Column(name = "to_user_id", nullable = false)
    private Long toUserId;

    @Column(length = 2000)
    private String content;

    /** text / image / activity */
    @Column(length = 16)
    private String type = "text";

    /** 图片地址或活动 id */
    @Column(length = 300)
    private String extra;

    @Column(name = "is_read", nullable = false)
    private Boolean readFlag = false;

    @Column(name = "create_time")
    private LocalDateTime createTime;
}
