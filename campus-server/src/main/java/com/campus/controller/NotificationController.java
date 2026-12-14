package com.campus.controller;

import com.campus.common.CurrentUser;
import com.campus.service.NotificationService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 通知：列表 / 未读数 / 标记已读 / 全部已读。
 */
@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    public Map<String, Object> list(@RequestParam(defaultValue = "1") int page,
                                    @RequestParam(defaultValue = "10") int pageSize,
                                    @RequestParam(required = false) String type) {
        return notificationService.list(CurrentUser.require(), page, pageSize, type);
    }

    @GetMapping("/unread-count")
    public Map<String, Object> unreadCount() {
        return notificationService.unreadCount(CurrentUser.require());
    }

    @PostMapping("/{id}/read")
    public Map<String, Object> markRead(@PathVariable Long id) {
        return notificationService.markRead(CurrentUser.require(), id);
    }

    @PostMapping("/read-all")
    public Map<String, Object> markAllRead() {
        return notificationService.markAllRead(CurrentUser.require());
    }
}
