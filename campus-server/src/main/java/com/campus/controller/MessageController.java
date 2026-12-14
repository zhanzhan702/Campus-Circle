package com.campus.controller;

import com.campus.dto.Requests;
import com.campus.service.MessageService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 私信：会话 / 消息 / 发送 / 打开会话 / 未读数。
 */
@RestController
@RequestMapping("/api/messages")
public class MessageController {

    private final MessageService messageService;

    public MessageController(MessageService messageService) {
        this.messageService = messageService;
    }

    @GetMapping("/conversations")
    public List<Map<String, Object>> conversations() {
        return messageService.conversations();
    }

    @GetMapping("/conversations/{id}/messages")
    public Map<String, Object> messages(@PathVariable Long id,
                                        @RequestParam(defaultValue = "1") int page,
                                        @RequestParam(defaultValue = "30") int pageSize) {
        return messageService.messages(id, page, pageSize);
    }

    @PostMapping("/conversations/{id}/messages")
    public Map<String, Object> send(@PathVariable Long id,
                                    @RequestBody(required = false) Requests.MessageSend request) {
        return messageService.send(id, request == null ? new Requests.MessageSend(null, "text", null) : request);
    }

    @PostMapping("/conversations/with/{userId}")
    public Map<String, Object> openWith(@PathVariable Long userId) {
        return messageService.openWith(userId);
    }

    @GetMapping("/unread-count")
    public Map<String, Object> unreadCount() {
        return messageService.unreadCount();
    }
}
