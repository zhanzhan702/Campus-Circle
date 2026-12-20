package com.campus.controller;

import com.campus.service.ActivityService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 活动分类字典：发布活动多选分类、活动列表按分类筛选使用。
 */
@RestController
@RequestMapping("/api/activity-categories")
public class ActivityCategoryController {

    private final ActivityService activityService;

    public ActivityCategoryController(ActivityService activityService) {
        this.activityService = activityService;
    }

    @GetMapping
    public List<Map<String, Object>> list() {
        return activityService.categories();
    }
}
