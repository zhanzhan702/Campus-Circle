package com.campus.service;

import com.campus.common.CurrentUser;
import com.campus.dto.Dtos;
import com.campus.entity.Activity;
import com.campus.entity.Enrollment;
import com.campus.entity.Evaluation;
import com.campus.entity.Favorite;
import com.campus.entity.Post;
import com.campus.entity.User;
import com.campus.repository.ActivityRepository;
import com.campus.repository.EnrollmentRepository;
import com.campus.repository.EvaluationRepository;
import com.campus.repository.FavoriteRepository;
import com.campus.repository.MessageRepository;
import com.campus.repository.NotificationRepository;
import com.campus.repository.PostLikeRepository;
import com.campus.repository.PostRepository;
import com.campus.repository.UserRepository;
import com.campus.security.LoginUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 「我的」：我的动态 / 报名 / 收藏 / 评价 / 概览。
 */
@Service
public class MyService {

    private final PostService postService;
    private final PostRepository postRepository;
    private final PostLikeRepository postLikeRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final FavoriteRepository favoriteRepository;
    private final EvaluationRepository evaluationRepository;
    private final NotificationRepository notificationRepository;
    private final MessageRepository messageRepository;
    private final UserRepository userRepository;
    private final ActivityRepository activityRepository;

    public MyService(PostService postService,
                     PostRepository postRepository,
                     PostLikeRepository postLikeRepository,
                     EnrollmentRepository enrollmentRepository,
                     FavoriteRepository favoriteRepository,
                     EvaluationRepository evaluationRepository,
                     NotificationRepository notificationRepository,
                     MessageRepository messageRepository,
                     UserRepository userRepository,
                     ActivityRepository activityRepository) {
        this.postService = postService;
        this.postRepository = postRepository;
        this.postLikeRepository = postLikeRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.favoriteRepository = favoriteRepository;
        this.evaluationRepository = evaluationRepository;
        this.notificationRepository = notificationRepository;
        this.messageRepository = messageRepository;
        this.userRepository = userRepository;
        this.activityRepository = activityRepository;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> myPosts(int page, int pageSize) {
        return postService.myPosts(page, pageSize);
    }

    /** 我的报名（含活动摘要、可评价状态） */
    @Transactional(readOnly = true)
    public List<Map<String, Object>> myEnrollments() {
        LoginUser loginUser = CurrentUser.require();
        List<Enrollment> enrollments = enrollmentRepository.findByUserIdOrderByCreateTimeDesc(loginUser.id())
                .stream()
                .filter(e -> !"cancelled".equals(e.getStatus()))
                .toList();
        if (enrollments.isEmpty()) {
            return List.of();
        }
        Set<Long> activityIds = enrollments.stream().map(Enrollment::getActivityId).collect(Collectors.toSet());
        Map<Long, Activity> activityMap = activityRepository.findAllById(activityIds).stream()
                .collect(Collectors.toMap(Activity::getId, Function.identity(), (a, b) -> a));
        Map<Long, Evaluation> evaluationMap = evaluationRepository
                .findByUserIdOrderByCreateTimeDesc(loginUser.id()).stream()
                .collect(Collectors.toMap(Evaluation::getActivityId, Function.identity(), (a, b) -> a));
        LocalDateTime now = LocalDateTime.now();
        List<Map<String, Object>> result = new ArrayList<>(enrollments.size());
        for (Enrollment enrollment : enrollments) {
            Activity activity = activityMap.get(enrollment.getActivityId());
            if (activity == null) {
                continue;
            }
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", enrollment.getId());
            item.put("activityId", enrollment.getActivityId());
            item.put("activityTitle", activity.getTitle());
            item.put("cover", activity.getCover());
            item.put("startTime", Dtos.fmt(activity.getStartTime()));
            item.put("endTime", Dtos.fmt(activity.getEndTime()));
            item.put("location", activity.getLocation());
            item.put("points", activity.getPoints());
            item.put("enrollStatus", enrollment.getStatus());
            item.put("displayStatus", Dtos.displayStatus(activity, now));
            item.put("needSignin", Boolean.TRUE.equals(activity.getNeedSignin()));
            item.put("evaluated", evaluationMap.containsKey(activity.getId()));
            item.put("createTime", Dtos.fmt(enrollment.getCreateTime()));
            result.add(item);
        }
        return result;
    }

    /** 我的收藏：动态 + 活动（数组，按收藏时间倒序） */
    @Transactional(readOnly = true)
    public List<Map<String, Object>> myFavorites() {
        LoginUser loginUser = CurrentUser.require();
        List<Favorite> favorites = favoriteRepository.findByUserIdOrderByCreateTimeDesc(loginUser.id());
        if (favorites.isEmpty()) {
            return List.of();
        }
        List<Long> postIds = favorites.stream().filter(f -> "post".equals(f.getTargetType()))
                .map(Favorite::getTargetId).toList();
        List<Long> activityIds = favorites.stream().filter(f -> "activity".equals(f.getTargetType()))
                .map(Favorite::getTargetId).toList();
        Map<Long, Map<String, Object>> postMap = new LinkedHashMap<>();
        if (!postIds.isEmpty()) {
            List<Post> posts = postRepository.findAllById(postIds);
            for (Map<String, Object> post : postService.mapPosts(posts, loginUser.id())) {
                postMap.put(((Number) post.get("id")).longValue(), post);
            }
        }
        Map<Long, Map<String, Object>> activityMap = new LinkedHashMap<>();
        if (!activityIds.isEmpty()) {
            for (Activity activity : activityRepository.findAllById(activityIds)) {
                long signupCount = enrollmentRepository
                        .countByActivityIdAndStatusNot(activity.getId(), "cancelled");
                activityMap.put(activity.getId(), Dtos.activityListItem(activity, signupCount,
                        postLikeRepository.countByTargetTypeAndTargetId("activity", activity.getId())));
            }
        }
        List<Map<String, Object>> result = new ArrayList<>(favorites.size());
        for (Favorite favorite : favorites) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", favorite.getId());
            item.put("targetType", favorite.getTargetType());
            item.put("post", "post".equals(favorite.getTargetType()) ? postMap.get(favorite.getTargetId()) : null);
            item.put("activity", "activity".equals(favorite.getTargetType())
                    ? activityMap.get(favorite.getTargetId()) : null);
            item.put("createTime", Dtos.fmt(favorite.getCreateTime()));
            result.add(item);
        }
        return result;
    }

    /** 我的评价 */
    @Transactional(readOnly = true)
    public List<Map<String, Object>> myEvaluations() {
        LoginUser loginUser = CurrentUser.require();
        List<Evaluation> evaluations = evaluationRepository
                .findByUserIdOrderByCreateTimeDesc(loginUser.id());
        if (evaluations.isEmpty()) {
            return List.of();
        }
        Map<Long, Activity> activityMap = activityRepository.findAllById(
                        evaluations.stream().map(Evaluation::getActivityId).collect(Collectors.toSet()))
                .stream().collect(Collectors.toMap(Activity::getId, Function.identity(), (a, b) -> a));
        List<Map<String, Object>> result = new ArrayList<>(evaluations.size());
        for (Evaluation evaluation : evaluations) {
            Activity activity = activityMap.get(evaluation.getActivityId());
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", evaluation.getId());
            item.put("activityId", evaluation.getActivityId());
            item.put("activityTitle", activity == null ? null : activity.getTitle());
            item.put("score", evaluation.getScore());
            item.put("content", evaluation.getContent());
            item.put("createTime", Dtos.fmt(evaluation.getCreateTime()));
            result.add(item);
        }
        return result;
    }

    /** 我的概览 */
    @Transactional(readOnly = true)
    public Map<String, Object> overview() {
        LoginUser loginUser = CurrentUser.require();
        User user = userRepository.findById(loginUser.id()).orElse(null);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("posts", postRepository.countByUserId(loginUser.id()));
        result.put("enrollments", enrollmentRepository.countByUserIdAndStatusNot(loginUser.id(), "cancelled"));
        result.put("favorites", favoriteRepository.countByUserId(loginUser.id()));
        result.put("notifications", notificationRepository.countByUserId(loginUser.id()));
        result.put("unreadMessages", messageRepository.countUnread(loginUser.id()));
        result.put("points", user == null ? 0 : (user.getPoints() == null ? 0 : user.getPoints()));
        result.put("pendingPosts", "admin".equals(loginUser.role())
                ? postRepository.countByStatus("pending") : 0);
        return result;
    }
}
