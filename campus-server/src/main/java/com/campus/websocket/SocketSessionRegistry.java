package com.campus.websocket;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import tools.jackson.databind.ObjectMapper;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * WebSocket 在线会话注册表：userId -> 该用户的全部连接（支持多标签页 / 多设备）。
 *
 * <p>只做单实例内存维护：本项目是单机部署，推送是「尽力而为」的增强通道，
 * 失败或离线时前端仍通过现有 REST 接口拉取，业务不受影响。</p>
 */
@Component
public class SocketSessionRegistry {

    /** 握手拦截器写入 attributes 的登录用户 id 键名 */
    public static final String ATTR_USER_ID = "userId";

    private static final Logger log = LoggerFactory.getLogger(SocketSessionRegistry.class);
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final Map<Long, Set<WebSocketSession>> sessions = new ConcurrentHashMap<>();

    public void register(Long userId, WebSocketSession session) {
        if (userId == null || session == null) {
            return;
        }
        sessions.computeIfAbsent(userId, key -> ConcurrentHashMap.newKeySet()).add(session);
    }

    /** 根据 session 的 attributes 找到用户并移除（连接关闭 / 出错时调用）。 */
    public void remove(WebSocketSession session) {
        if (session == null) {
            return;
        }
        Object value = session.getAttributes().get(ATTR_USER_ID);
        if (!(value instanceof Long userId)) {
            return;
        }
        Set<WebSocketSession> userSessions = sessions.get(userId);
        if (userSessions != null) {
            userSessions.remove(session);
            if (userSessions.isEmpty()) {
                sessions.remove(userId, userSessions);
            }
        }
    }

    public int onlineUserCount() {
        return sessions.size();
    }

    /** 给某个用户的所有在线连接推送一条 JSON 事件，返回实际发送的连接数。 */
    public int sendToUser(Long userId, Map<String, Object> payload) {
        if (userId == null || payload == null) {
            return 0;
        }
        Set<WebSocketSession> userSessions = sessions.get(userId);
        if (userSessions == null || userSessions.isEmpty()) {
            return 0;
        }
        String json;
        try {
            json = objectMapper.writeValueAsString(payload);
        } catch (Exception e) {
            log.warn("WebSocket 事件序列化失败: {}", e.getMessage());
            return 0;
        }
        int sent = 0;
        for (WebSocketSession session : userSessions) {
            if (sendText(session, json)) {
                sent++;
            }
        }
        return sent;
    }

    /** 给单个连接发送一条事件（握手后的 connected、心跳 pong 等）。 */
    public boolean sendToSession(WebSocketSession session, Map<String, Object> payload) {
        if (session == null || payload == null) {
            return false;
        }
        try {
            return sendText(session, objectMapper.writeValueAsString(payload));
        } catch (Exception e) {
            log.warn("WebSocket 事件序列化失败: {}", e.getMessage());
            return false;
        }
    }

    private boolean sendText(WebSocketSession session, String json) {
        if (session == null || !session.isOpen()) {
            remove(session);
            return false;
        }
        try {
            // WebSocketSession.sendMessage 不是线程安全的，多个业务线程同时推送时串行化
            synchronized (session) {
                session.sendMessage(new TextMessage(json));
            }
            return true;
        } catch (Exception e) {
            log.debug("WebSocket 发送失败（连接可能已断开）: {}", e.getMessage());
            remove(session);
            try {
                if (session.isOpen()) {
                    session.close(CloseStatus.SERVER_ERROR);
                }
            } catch (Exception ignored) {
                /* 连接已不可用 */
            }
            return false;
        }
    }
}
