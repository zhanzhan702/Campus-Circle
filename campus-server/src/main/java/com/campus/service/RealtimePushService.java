package com.campus.service;

import com.campus.dto.Dtos;
import com.campus.entity.Message;
import com.campus.entity.Notification;
import com.campus.repository.MessageRepository;
import com.campus.repository.NotificationRepository;
import com.campus.websocket.SocketSessionRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 实时推送：在业务事务提交后，通过 WebSocket 把私信 / 系统通知 / 未读数推给在线用户。
 *
 * <p>推送是尽力而为的增强通道：用户离线或连接失败时事件不会丢失（已写入数据库），
 * 前端仍通过原有 REST 接口在进入页面 / 下拉刷新 / 重连后拉取。</p>
 */
@Service
public class RealtimePushService {

    private static final Logger log = LoggerFactory.getLogger(RealtimePushService.class);
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final SocketSessionRegistry registry;
    private final MessageRepository messageRepository;
    private final NotificationRepository notificationRepository;

    public RealtimePushService(SocketSessionRegistry registry,
                               MessageRepository messageRepository,
                               NotificationRepository notificationRepository) {
        this.registry = registry;
        this.messageRepository = messageRepository;
        this.notificationRepository = notificationRepository;
    }

    /** 私信已发送：推给接收方（同一用户多个标签页/设备都会收到）。 */
    public void messageCreated(Long toUserId, Message message) {
        afterCommit(() -> {
            Map<String, Object> payload = base("message", toUserId);
            payload.put("conversationId", message.getConversationId());
            payload.put("message", Dtos.message(message, toUserId));
            registry.sendToUser(toUserId, payload);
        });
    }

    /** 新建一条通知（报名成功、签到成功、审核结果、评论等业务统一走这里）。 */
    public void notificationCreated(Long userId, Notification notification) {
        afterCommit(() -> {
            Map<String, Object> payload = base("notification", userId);
            payload.put("notification", Dtos.notification(notification));
            registry.sendToUser(userId, payload);
        });
    }

    /** 管理员批量通知：逐用户推送，每人只收到自己的通知。 */
    public void notificationsCreated(List<Notification> notifications) {
        if (notifications == null || notifications.isEmpty()) {
            return;
        }
        afterCommit(() -> {
            for (Notification notification : notifications) {
                Map<String, Object> payload = base("notification", notification.getUserId());
                payload.put("notification", Dtos.notification(notification));
                registry.sendToUser(notification.getUserId(), payload);
            }
        });
    }

    /** 已读/未读数变化（打开会话、标记已读、全部已读）：让同一用户的其他标签页同步红点。 */
    public void unreadChanged(Long userId) {
        afterCommit(() -> registry.sendToUser(userId, base("unread", userId)));
    }

    private Map<String, Object> base(String type, Long userId) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("type", type);
        payload.put("unreadMessages", messageRepository.countUnread(userId));
        payload.put("unreadNotifications", notificationRepository.countByUserIdAndReadFlagFalse(userId));
        payload.put("time", LocalDateTime.now().format(TIME));
        return payload;
    }

    /**
     * 事务提交后再执行推送：避免「事务回滚但消息已经发出去」。
     * 推送异常只记日志，不影响主业务返回。
     */
    private void afterCommit(Runnable action) {
        Runnable safe = () -> {
            try {
                action.run();
            } catch (Exception e) {
                log.warn("WebSocket 实时推送失败（不影响主业务）: {}", e.getMessage());
            }
        };
        if (TransactionSynchronizationManager.isSynchronizationActive()
                && TransactionSynchronizationManager.isActualTransactionActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    safe.run();
                }
            });
        } else {
            safe.run();
        }
    }
}
