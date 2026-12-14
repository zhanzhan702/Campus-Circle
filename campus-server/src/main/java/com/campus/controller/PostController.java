package com.campus.controller;

import com.campus.dto.Requests;
import com.campus.service.PostService;
import jakarta.validation.Valid;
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
 * 动态广场：列表 / 详情 / 发布 / 点赞 / 收藏 / 评论 / 话题。
 */
@RestController
@RequestMapping("/api")
public class PostController {

    private final PostService postService;

    public PostController(PostService postService) {
        this.postService = postService;
    }

    @GetMapping("/posts")
    public Map<String, Object> list(@RequestParam(defaultValue = "1") int page,
                                    @RequestParam(defaultValue = "10") int pageSize,
                                    @RequestParam(required = false) String topic,
                                    @RequestParam(required = false) String keyword,
                                    @RequestParam(required = false) String type,
                                    @RequestParam(required = false) String sort,
                                    @RequestParam(required = false) Long userId,
                                    @RequestParam(required = false) String status) {
        return postService.list(topic, keyword, type, sort, userId, status, page, pageSize);
    }

    @GetMapping("/posts/{id}")
    public Map<String, Object> detail(@PathVariable Long id) {
        return postService.detail(id);
    }

    @PostMapping("/posts")
    public Map<String, Object> create(@Valid @RequestBody Requests.PostCreate request) {
        return postService.create(request);
    }

    @PostMapping("/posts/{id}/like")
    public Map<String, Object> like(@PathVariable Long id) {
        return postService.toggleLike(id);
    }

    @PostMapping("/posts/{id}/favorite")
    public Map<String, Object> favorite(@PathVariable Long id) {
        return postService.toggleFavorite(id);
    }

    @GetMapping("/posts/{id}/comments")
    public List<Map<String, Object>> comments(@PathVariable Long id) {
        return postService.comments(id);
    }

    @PostMapping("/posts/{id}/comments")
    public Map<String, Object> addComment(@PathVariable Long id,
                                          @Valid @RequestBody Requests.CommentCreate request) {
        return postService.addComment(id, request);
    }

    @PostMapping("/comments/{id}/like")
    public Map<String, Object> commentLike(@PathVariable Long id) {
        return postService.toggleCommentLike(id);
    }

    @GetMapping("/topics")
    public List<Map<String, Object>> topics() {
        return postService.topics();
    }
}
