package com.campus.service;

import com.campus.common.ApiException;
import com.campus.common.CurrentUser;
import com.campus.common.Results;
import com.campus.dto.Dtos;
import com.campus.dto.Requests;
import com.campus.entity.Post;
import com.campus.entity.User;
import com.campus.repository.ActivityRepository;
import com.campus.repository.PostRepository;
import com.campus.repository.UserRepository;
import com.campus.security.LoginUser;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 管理员：动态审核 / 用户管理 / 系统通知 / 数据概览。
 */
@Service
public class AdminService {

    private final PostRepository postRepository;
    private final UserRepository userRepository;
    private final ActivityRepository activityRepository;
    private final PostService postService;
    private final NotificationService notificationService;

    public AdminService(PostRepository postRepository,
                        UserRepository userRepository,
                        ActivityRepository activityRepository,
                        PostService postService,
                        NotificationService notificationService) {
        this.postRepository = postRepository;
        this.userRepository = userRepository;
        this.activityRepository = activityRepository;
        this.postService = postService;
        this.notificationService = notificationService;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> posts(String status, int page, int pageSize) {
        LoginUser admin = CurrentUser.requireAdmin();
        int safePage = Math.max(1, page);
        int safeSize = Math.min(Math.max(1, pageSize), 100);
        String effectiveStatus = status == null || status.isBlank() ? "pending" : status.trim();
        Pageable pageable = PageRequest.of(safePage - 1, safeSize, Sort.by(Sort.Order.desc("createTime")));
        Page<Post> result = postRepository.findByStatusOrderByCreateTimeDesc(effectiveStatus, pageable);
        List<Map<String, Object>> data = postService.mapPosts(result.getContent(), admin.id());
        return Dtos.page(data, result.getTotalElements(), safePage, safeSize);
    }

    @Transactional
    public Map<String, Object> review(Long id, Requests.Review request) {
        LoginUser admin = CurrentUser.requireAdmin();
        Post post = postRepository.findById(id)
                .orElseThrow(() -> new ApiException(404, "动态不存在"));
        String action = request.action() == null ? "" : request.action().trim();
        String reason = request.reason() == null ? "" : request.reason().trim();
        String status;
        String title;
        String content;
        switch (action) {
            case "approve" -> {
                status = "approved";
                title = "动态审核通过";
                content = "你的动态已通过审核，现在可以在校园广场中看到啦～";
            }
            case "reject" -> {
                status = "rejected";
                title = "动态未通过审核";
                content = "你的动态未通过审核" + (reason.isEmpty() ? "。" : "，原因：" + reason);
            }
            case "hide" -> {
                status = "hidden";
                title = "动态已被隐藏";
                content = "你的动态已被管理员隐藏" + (reason.isEmpty() ? "。" : "，原因：" + reason);
            }
            default -> throw new ApiException(400, "action 只能是 approve / reject / hide");
        }
        post.setStatus(status);
        postRepository.save(post);
        notificationService.create(post.getUserId(), "admin", title, content, "post", post.getId());
        return postService.mapPost(post, admin.id());
    }

    @Transactional(readOnly = true)
    public Map<String, Object> users(String keyword, int page, int pageSize) {
        CurrentUser.requireAdmin();
        int safePage = Math.max(1, page);
        int safeSize = Math.min(Math.max(1, pageSize), 100);
        Pageable pageable = PageRequest.of(safePage - 1, safeSize,
                Sort.by(Sort.Order.asc("id")));
        Page<User> result = userRepository.search(keyword == null ? "" : keyword.trim(), pageable);
        List<Map<String, Object>> data = new ArrayList<>();
        for (User user : result.getContent()) {
            data.add(Dtos.userFull(user));
        }
        return Dtos.page(data, result.getTotalElements(), safePage, safeSize);
    }

    @Transactional
    public Map<String, Object> updateUserStatus(Long id, Requests.UserStatus request) {
        CurrentUser.requireAdmin();
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ApiException(404, "用户不存在"));
        if (request.status() != 0 && request.status() != 1) {
            throw new ApiException(400, "status 只能是 0（禁用）或 1（启用）");
        }
        user.setStatus(request.status());
        userRepository.save(user);
        return Dtos.userFull(user);
    }

    @Transactional
    public Map<String, Object> sendNotification(Requests.AdminNotification request) {
        CurrentUser.requireAdmin();
        int count = notificationService.broadcast(request.title().trim(),
                request.content() == null ? "" : request.content(),
                request.target(), request.role(), request.userId());
        return Results.of("count", count, "success", true);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> statistics() {
        CurrentUser.requireAdmin();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("users", userRepository.count());
        result.put("posts", postRepository.count());
        result.put("activities", activityRepository.count());
        result.put("pendingPosts", postRepository.countByStatus("pending"));
        return result;
    }
}
