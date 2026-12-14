package com.campus.controller;

import com.campus.dto.Requests;
import com.campus.service.AdminService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 管理员：动态审核 / 用户管理 / 系统通知 / 数据概览。
 */
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/posts")
    public Map<String, Object> posts(@RequestParam(defaultValue = "1") int page,
                                     @RequestParam(defaultValue = "10") int pageSize,
                                     @RequestParam(required = false) String status) {
        return adminService.posts(status, page, pageSize);
    }

    @PostMapping("/posts/{id}/review")
    public Map<String, Object> review(@PathVariable Long id,
                                      @Valid @RequestBody Requests.Review request) {
        return adminService.review(id, request);
    }

    @GetMapping("/users")
    public Map<String, Object> users(@RequestParam(defaultValue = "1") int page,
                                     @RequestParam(defaultValue = "10") int pageSize,
                                     @RequestParam(required = false) String keyword) {
        return adminService.users(keyword, page, pageSize);
    }

    @PostMapping("/users/{id}/status")
    public Map<String, Object> updateUserStatus(@PathVariable Long id,
                                                @Valid @RequestBody Requests.UserStatus request) {
        return adminService.updateUserStatus(id, request);
    }

    @PostMapping("/notifications")
    public Map<String, Object> sendNotification(@Valid @RequestBody Requests.AdminNotification request) {
        return adminService.sendNotification(request);
    }

    @GetMapping("/statistics")
    public Map<String, Object> statistics() {
        return adminService.statistics();
    }
}
