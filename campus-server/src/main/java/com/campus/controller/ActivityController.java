package com.campus.controller;

import com.campus.dto.Requests;
import com.campus.service.ActivityService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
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
 * 活动：列表 / 详情 / 发布 / 报名 / 取消 / 签到 / 名单 / 统计 / 评价 / 收藏。
 */
@RestController
@RequestMapping("/api/activities")
public class ActivityController {

    private final ActivityService activityService;

    public ActivityController(ActivityService activityService) {
        this.activityService = activityService;
    }

    @GetMapping
    public Map<String, Object> list(@RequestParam(defaultValue = "1") int page,
                                    @RequestParam(defaultValue = "10") int pageSize,
                                    @RequestParam(required = false) String category,
                                    @RequestParam(required = false) String status,
                                    @RequestParam(required = false) String keyword,
                                    @RequestParam(required = false) Integer mine) {
        return activityService.list(category, status, keyword, mine, page, pageSize);
    }

    @GetMapping("/{id}")
    public Map<String, Object> detail(@PathVariable Long id) {
        return activityService.detail(id);
    }

    @PostMapping
    public Map<String, Object> create(@Valid @RequestBody Requests.ActivityCreate request) {
        return activityService.create(request);
    }

    @DeleteMapping("/{id}")
    public Map<String, Object> delete(@PathVariable Long id) {
        return activityService.delete(id);
    }

    @PostMapping("/{id}/enroll")
    public Map<String, Object> enroll(@PathVariable Long id,
                                      @RequestBody(required = false) Requests.Enroll request) {
        return activityService.enroll(id, request);
    }

    @DeleteMapping("/{id}/enroll")
    public Map<String, Object> cancel(@PathVariable Long id) {
        return activityService.cancel(id);
    }

    @PostMapping("/{id}/checkin")
    public Map<String, Object> checkin(@PathVariable Long id,
                                       @RequestBody(required = false) Requests.Checkin request) {
        return activityService.checkin(id, request);
    }

    @PostMapping("/{id}/makeup")
    public Map<String, Object> applyMakeup(@PathVariable Long id,
                                           @RequestBody(required = false) Requests.MakeupApply request) {
        return activityService.applyMakeup(id, request);
    }

    @GetMapping("/{id}/makeup-requests")
    public List<Map<String, Object>> makeupRequests(@PathVariable Long id) {
        return activityService.makeupRequests(id);
    }

    @PostMapping("/{id}/makeup-requests/{enrollmentId}/review")
    public Map<String, Object> reviewMakeup(@PathVariable Long id, @PathVariable Long enrollmentId,
                                            @RequestBody(required = false) Requests.MakeupReview request) {
        return activityService.reviewMakeup(id, enrollmentId, request);
    }

    @GetMapping("/{id}/participants")
    public List<Map<String, Object>> participants(@PathVariable Long id) {
        return activityService.participants(id);
    }

    @GetMapping("/{id}/statistics")
    public Map<String, Object> statistics(@PathVariable Long id) {
        return activityService.statistics(id);
    }

    @PostMapping("/{id}/evaluate")
    public Map<String, Object> evaluate(@PathVariable Long id,
                                        @Valid @RequestBody Requests.Evaluate request) {
        return activityService.evaluate(id, request);
    }

    @GetMapping("/{id}/evaluations")
    public List<Map<String, Object>> evaluations(@PathVariable Long id) {
        return activityService.evaluations(id);
    }

    @PostMapping("/{id}/like")
    public Map<String, Object> like(@PathVariable Long id) {
        return activityService.toggleLike(id);
    }

    @PostMapping("/{id}/favorite")
    public Map<String, Object> favorite(@PathVariable Long id) {
        return activityService.toggleFavorite(id);
    }
}
