package com.campus.service;

import com.campus.common.ApiException;
import com.campus.common.CurrentUser;
import com.campus.common.Results;
import com.campus.dto.Dtos;
import com.campus.dto.Requests;
import com.campus.entity.Conversation;
import com.campus.entity.Message;
import com.campus.entity.User;
import com.campus.repository.ConversationRepository;
import com.campus.repository.MessageRepository;
import com.campus.repository.UserRepository;
import com.campus.repository.UserBlockRepository;
import com.campus.security.LoginUser;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 私信：会话列表 / 消息列表（进入即已读）/ 发送 / 打开会话 / 未读数。
 */
@Service
public class MessageService {

    private final ConversationRepository conversationRepository;
    private final MessageRepository messageRepository;
    private final UserRepository userRepository;
    private final RealtimePushService realtimePushService;
    private final UserBlockRepository userBlockRepository;

    public MessageService(ConversationRepository conversationRepository,
                          MessageRepository messageRepository,
                          UserRepository userRepository,
                          RealtimePushService realtimePushService,
                          UserBlockRepository userBlockRepository) {
        this.conversationRepository = conversationRepository;
        this.messageRepository = messageRepository;
        this.userRepository = userRepository;
        this.realtimePushService = realtimePushService;
        this.userBlockRepository = userBlockRepository;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> conversations() {
        LoginUser loginUser = CurrentUser.require();
        List<Conversation> conversations = conversationRepository.findMine(loginUser.id());
        if (conversations.isEmpty()) {
            return List.of();
        }
        List<Long> otherIds = conversations.stream()
                .map(c -> otherUserId(c, loginUser.id()))
                .toList();
        Map<Long, User> users = userRepository.findAllById(otherIds).stream()
                .collect(Collectors.toMap(User::getId, Function.identity(), (a, b) -> a));
        List<Map<String, Object>> result = new ArrayList<>(conversations.size());
        for (Conversation conversation : conversations) {
            Long otherId = otherUserId(conversation, loginUser.id());
            int unread = loginUser.id().equals(conversation.getUserA())
                    ? nvl(conversation.getUnreadA())
                    : nvl(conversation.getUnreadB());
            result.add(Dtos.conversation(conversation, users.get(otherId), unread));
        }
        return result;
    }

    @Transactional
    public Map<String, Object> messages(Long conversationId, int page, int pageSize) {
        LoginUser loginUser = CurrentUser.require();
        Conversation conversation = getMemberConversation(conversationId, loginUser.id());
        // 进入消息列表：把当前用户在该会话中的未读消息全部标记已读，并清零会话未读数
        messageRepository.markConversationRead(conversationId, loginUser.id());
        if (loginUser.id().equals(conversation.getUserA())) {
            conversation.setUnreadA(0);
        } else {
            conversation.setUnreadB(0);
        }
        conversationRepository.save(conversation);
        // 打开会话即已读：让同一用户的其他标签页同步红点（事务提交后推送）
        realtimePushService.unreadChanged(loginUser.id());
        int safePage = Math.max(1, page);
        int safeSize = Math.min(Math.max(1, pageSize), 100);
        Pageable pageable = PageRequest.of(safePage - 1, safeSize);
        Page<Message> result = messageRepository
                .findByConversationIdOrderByCreateTimeAsc(conversationId, pageable);
        List<Map<String, Object>> data = result.getContent().stream()
                .map(message -> Dtos.message(message, loginUser.id()))
                .toList();
        return Dtos.page(data, result.getTotalElements(), safePage, safeSize);
    }

    @Transactional
    public Map<String, Object> send(Long conversationId, Requests.MessageSend request) {
        LoginUser loginUser = CurrentUser.require();
        Conversation conversation = getMemberConversation(conversationId, loginUser.id());
        String type = request == null || request.type() == null || request.type().isBlank()
                ? "text" : request.type().trim();
        if (!List.of("text", "image", "activity").contains(type)) {
            type = "text";
        }
        String content = request == null || request.content() == null ? "" : request.content().trim();
        String extra = request == null ? null : request.extra();
        if (content.isEmpty() && (extra == null || extra.isBlank())) {
            throw new ApiException(400, "消息内容不能为空");
        }
        Long toUserId = otherUserId(conversation, loginUser.id());
        if (userBlockRepository.existsByUserIdAndBlockedUserId(toUserId, loginUser.id())) {
            throw new ApiException(403, "对方已将你加入黑名单，无法发送消息");
        }
        if (userBlockRepository.existsByUserIdAndBlockedUserId(loginUser.id(), toUserId)) {
            throw new ApiException(403, "你已将对方加入黑名单，请先移出黑名单再发送消息");
        }
        Message message = new Message();
        message.setConversationId(conversationId);
        message.setFromUserId(loginUser.id());
        message.setToUserId(toUserId);
        message.setContent(content);
        message.setType(type);
        message.setExtra(extra);
        message.setReadFlag(false);
        message.setCreateTime(LocalDateTime.now());
        messageRepository.save(message);

        conversation.setLastMessage(content.isEmpty() ? "[" + type + "]" : content);
        conversation.setLastTime(message.getCreateTime());
        if (loginUser.id().equals(conversation.getUserA())) {
            conversation.setUnreadB(nvl(conversation.getUnreadB()) + 1);
        } else {
            conversation.setUnreadA(nvl(conversation.getUnreadA()) + 1);
        }
        conversationRepository.save(conversation);
        // 事务提交后把新消息实时推给接收方（离线则由前端下次拉取兜底）
        realtimePushService.messageCreated(toUserId, message);
        return Dtos.message(message, loginUser.id());
    }

    @Transactional
    public Map<String, Object> openWith(Long otherUserId) {
        LoginUser loginUser = CurrentUser.require();
        if (otherUserId == null || otherUserId.equals(loginUser.id())) {
            throw new ApiException(400, "不能和自己发起私信");
        }
        userRepository.findById(otherUserId)
                .orElseThrow(() -> new ApiException(404, "用户不存在"));
        if (userBlockRepository.existsByUserIdAndBlockedUserId(otherUserId, loginUser.id())) {
            throw new ApiException(403, "对方已将你加入黑名单，无法发起私信");
        }
        if (userBlockRepository.existsByUserIdAndBlockedUserId(loginUser.id(), otherUserId)) {
            throw new ApiException(403, "你已将对方加入黑名单，请先移出黑名单再私信");
        }
        long a = Math.min(loginUser.id(), otherUserId);
        long b = Math.max(loginUser.id(), otherUserId);
        Conversation conversation = conversationRepository.findByUserAAndUserB(a, b).orElse(null);
        if (conversation == null) {
            conversation = new Conversation();
            conversation.setUserA(a);
            conversation.setUserB(b);
            conversation.setLastMessage("");
            conversation.setLastTime(LocalDateTime.now());
            conversation.setUnreadA(0);
            conversation.setUnreadB(0);
            conversationRepository.save(conversation);
        }
        return Results.of("id", conversation.getId());
    }

    @Transactional(readOnly = true)
    public Map<String, Object> unreadCount() {
        LoginUser loginUser = CurrentUser.require();
        return Results.of("count", messageRepository.countUnread(loginUser.id()));
    }

    private Conversation getMemberConversation(Long conversationId, Long userId) {
        Conversation conversation = conversationRepository.findById(conversationId)
                .orElseThrow(() -> new ApiException(404, "会话不存在"));
        if (!userId.equals(conversation.getUserA()) && !userId.equals(conversation.getUserB())) {
            throw new ApiException(403, "无权访问该会话");
        }
        return conversation;
    }

    private static Long otherUserId(Conversation conversation, Long userId) {
        return userId.equals(conversation.getUserA()) ? conversation.getUserB() : conversation.getUserA();
    }

    private static int nvl(Integer value) {
        return value == null ? 0 : value;
    }
}
