package com.campus.service;

import com.campus.common.ApiException;
import com.campus.common.Results;
import com.campus.dto.Dtos;
import com.campus.entity.Notification;
import com.campus.entity.User;
import com.campus.repository.NotificationRepository;
import com.campus.repository.UserRepository;
import com.campus.security.LoginUser;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 通知：列表 / 未读数 / 标记已读 / 写通知。
 */
@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final RealtimePushService realtimePushService;

    public NotificationService(NotificationRepository notificationRepository, UserRepository userRepository,
                               RealtimePushService realtimePushService) {
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
        this.realtimePushService = realtimePushService;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> list(LoginUser loginUser, int page, int pageSize, String type) {
        int safePage = Math.max(1, page);
        int safeSize = Math.min(Math.max(1, pageSize), 100);
        Pageable pageable = PageRequest.of(safePage - 1, safeSize, Sort.by(Sort.Order.desc("createTime")));
        Page<Notification> result = (type == null || type.isBlank())
                ? notificationRepository.findByUserIdOrderByCreateTimeDesc(loginUser.id(), pageable)
                : notificationRepository.findByUserIdAndTypeOrderByCreateTimeDesc(loginUser.id(), type.trim(), pageable);
        List<Map<String, Object>> data = result.getContent().stream().map(Dtos::notification).toList();
        return Dtos.page(data, result.getTotalElements(), safePage, safeSize);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> unreadCount(LoginUser loginUser) {
        return Results.of("count", notificationRepository.countByUserIdAndReadFlagFalse(loginUser.id()));
    }

    @Transactional
    public Map<String, Object> markRead(LoginUser loginUser, Long id) {
        Notification notification = notificationRepository.findById(id)
                .orElseThrow(() -> new ApiException(404, "通知不存在"));
        if (!notification.getUserId().equals(loginUser.id()) && !"admin".equals(loginUser.role())) {
            throw new ApiException(403, "无法操作他人的通知");
        }
        notification.setReadFlag(true);
        notificationRepository.save(notification);
        realtimePushService.unreadChanged(notification.getUserId());
        return Results.of("success", true, "id", notification.getId());
    }

    @Transactional
    public Map<String, Object> markAllRead(LoginUser loginUser) {
        int updated = notificationRepository.markAllRead(loginUser.id());
        realtimePushService.unreadChanged(loginUser.id());
        return Results.of("success", true, "count", updated);
    }

    /** 写一条通知（供各业务调用） */
    @Transactional
    public void create(Long userId, String type, String title, String content, String refType, Long refId) {
        if (isActivityRecommendation(title)) {
            User recipient = userRepository.findById(userId).orElse(null);
            // 活动推荐只面向学生：教师 / 管理员不接收保存，也不实时推送
            if (recipient == null || !"student".equals(recipient.getRole())) {
                return;
            }
        }
        Notification notification = new Notification();
        notification.setUserId(userId);
        notification.setType(type);
        notification.setTitle(title);
        notification.setContent(content);
        notification.setRefType(refType);
        notification.setRefId(refId);
        notification.setReadFlag(false);
        notification.setCreateTime(LocalDateTime.now());
        notificationRepository.save(notification);
        // 事务提交后实时推送（各业务调用点无需改动）
        realtimePushService.notificationCreated(userId, notification);
    }

    /** 管理员批量发通知：target = all / role / user */
    @Transactional
    public int broadcast(String title, String content, String target, String role, Long userId) {
        List<User> targets = new ArrayList<>();
        String effectiveTarget = target == null || target.isBlank() ? "all" : target.trim();
        switch (effectiveTarget) {
            case "all" -> targets.addAll(userRepository.findAll());
            case "role" -> {
                if (role == null || role.isBlank()) {
                    throw new ApiException(400, "按角色发送通知时必须指定 role");
                }
                targets.addAll(userRepository.findByRole(role.trim()));
            }
            case "user" -> {
                if (userId == null) {
                    throw new ApiException(400, "指定用户发送通知时必须提供 userId");
                }
                User user = userRepository.findById(userId)
                        .orElseThrow(() -> new ApiException(404, "用户不存在"));
                targets.add(user);
            }
            default -> throw new ApiException(400, "target 只能是 all / role / user");
        }
        LocalDateTime now = LocalDateTime.now();
        List<Notification> list = new ArrayList<>(targets.size());
        for (User user : targets) {
            // 活动推荐只面向学生：广播 / 按角色 / 指定用户发送时都跳过教师与管理员
            if (isActivityRecommendation(title) && !"student".equals(user.getRole())) {
                continue;
            }
            Notification notification = new Notification();
            notification.setUserId(user.getId());
            notification.setType("system");
            notification.setTitle(title);
            notification.setContent(content);
            notification.setReadFlag(false);
            notification.setCreateTime(now);
            list.add(notification);
        }
        notificationRepository.saveAll(list);
        realtimePushService.notificationsCreated(list);
        return list.size();
    }

    private static boolean isActivityRecommendation(String title) {
        return title != null && title.trim().startsWith("活动推荐");
    }
}
