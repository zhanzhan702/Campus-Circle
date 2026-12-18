package com.campus.websocket;

import com.campus.repository.MessageRepository;
import com.campus.repository.NotificationRepository;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 校园圈 WebSocket 端点（/ws?token=JWT）。
 *
 * <p>只负责连接建立/关闭与心跳；业务事件（私信、通知、未读数）由
 * {@link com.campus.service.RealtimePushService} 在事务提交后主动推送。</p>
 */
@Component
public class CampusWebSocketHandler extends TextWebSocketHandler {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final SocketSessionRegistry registry;
    private final MessageRepository messageRepository;
    private final NotificationRepository notificationRepository;

    public CampusWebSocketHandler(SocketSessionRegistry registry,
                                  MessageRepository messageRepository,
                                  NotificationRepository notificationRepository) {
        this.registry = registry;
        this.messageRepository = messageRepository;
        this.notificationRepository = notificationRepository;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        Object value = session.getAttributes().get(SocketSessionRegistry.ATTR_USER_ID);
        if (!(value instanceof Long userId)) {
            session.close(CloseStatus.POLICY_VIOLATION);
            return;
        }
        registry.register(userId, session);
        // 连接建立后先下发一次当前未读数，前端用于校准 tabBar 红点
        Map<String, Object> hello = new LinkedHashMap<>();
        hello.put("type", "connected");
        hello.put("userId", userId);
        hello.put("unreadMessages", messageRepository.countUnread(userId));
        hello.put("unreadNotifications", notificationRepository.countByUserIdAndReadFlagFalse(userId));
        hello.put("time", LocalDateTime.now().format(TIME));
        registry.sendToSession(session, hello);
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) {
        String payload = message.getPayload();
        // 前端心跳：{"type":"ping"} -> {"type":"pong"}
        if (payload != null && payload.contains("ping")) {
            Map<String, Object> pong = new LinkedHashMap<>();
            pong.put("type", "pong");
            pong.put("time", LocalDateTime.now().format(TIME));
            registry.sendToSession(session, pong);
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        registry.remove(session);
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) {
        registry.remove(session);
        try {
            if (session.isOpen()) {
                session.close(CloseStatus.SERVER_ERROR);
            }
        } catch (Exception ignored) {
            /* 连接已不可用 */
        }
    }
}
