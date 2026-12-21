package com.campus.controller;

import com.campus.service.UserBlockService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 用户黑名单：列表 / 添加 / 移除。
 */
@RestController
@RequestMapping("/api/blocks")
public class UserBlockController {

    private final UserBlockService userBlockService;

    public UserBlockController(UserBlockService userBlockService) {
        this.userBlockService = userBlockService;
    }

    @GetMapping
    public List<Map<String, Object>> list() {
        return userBlockService.list();
    }

    @PostMapping("/{userId}")
    public Map<String, Object> add(@PathVariable Long userId) {
        return userBlockService.add(userId);
    }

    @DeleteMapping("/{userId}")
    public Map<String, Object> remove(@PathVariable Long userId) {
        return userBlockService.remove(userId);
    }
}
