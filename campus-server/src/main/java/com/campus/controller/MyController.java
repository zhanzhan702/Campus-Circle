package com.campus.controller;

import com.campus.service.MyService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 「我的」相关接口。
 */
@RestController
@RequestMapping("/api/my")
public class MyController {

    private final MyService myService;

    public MyController(MyService myService) {
        this.myService = myService;
    }

    @GetMapping("/posts")
    public Map<String, Object> posts(@RequestParam(defaultValue = "1") int page,
                                     @RequestParam(defaultValue = "10") int pageSize) {
        return myService.myPosts(page, pageSize);
    }

    @GetMapping("/enrollments")
    public List<Map<String, Object>> enrollments() {
        return myService.myEnrollments();
    }

    @GetMapping("/activities")
    public List<Map<String, Object>> activities() {
        return myService.myActivities();
    }

    @GetMapping("/favorites")
    public List<Map<String, Object>> favorites() {
        return myService.myFavorites();
    }

    @GetMapping("/evaluations")
    public List<Map<String, Object>> evaluations() {
        return myService.myEvaluations();
    }

    @GetMapping("/overview")
    public Map<String, Object> overview() {
        return myService.overview();
    }
}
