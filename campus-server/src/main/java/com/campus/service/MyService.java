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
import com.campus.repository.UserBlockRepository;
import com.campus.security.LoginUser;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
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
    private final UserBlockRepository userBlockRepository;

    public MyService(PostService postService,
                     PostRepository postRepository,
                     PostLikeRepository postLikeRepository,
                     EnrollmentRepository enrollmentRepository,
                     FavoriteRepository favoriteRepository,
                     EvaluationRepository evaluationRepository,
                     NotificationRepository notificationRepository,
                     MessageRepository messageRepository,
                     UserRepository userRepository,
                     ActivityRepository activityRepository,
                     UserBlockRepository userBlockRepository) {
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
        this.userBlockRepository = userBlockRepository;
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
            item.put("makeupStatus", enrollment.getMakeupStatus());
            item.put("displayStatus", Dtos.displayStatus(activity, now));
            item.put("needSignin", Boolean.TRUE.equals(activity.getNeedSignin()));
            item.put("evaluated", evaluationMap.containsKey(activity.getId()));
            item.put("createTime", Dtos.fmt(enrollment.getCreateTime()));
            result.add(item);
        }
        return result;
    }

    /**
     * 「我的活动」：我报名的（未取消）+ 我发布的（负责人），去重合并。
     * 返回角色（owner/participant）、阶段（pending/ongoing/finished）、签到与评价状态，供统一活动列表使用。
     */
    @Transactional(readOnly = true)
    public List<Map<String, Object>> myActivities() {
        LoginUser loginUser = CurrentUser.require();
        Long me = loginUser.id();
        LocalDateTime now = LocalDateTime.now();
        Map<Long, Enrollment> enrollMap = new LinkedHashMap<>();
        for (Enrollment e : enrollmentRepository.findByUserIdOrderByCreateTimeDesc(me)) {
            if (!"cancelled".equals(e.getStatus())) {
                enrollMap.putIfAbsent(e.getActivityId(), e);
            }
        }
        List<Activity> owned = activityRepository
                .findByCreatorIdOrderByCreateTimeDesc(me, PageRequest.of(0, 200)).getContent();
        Map<Long, Activity> activityMap = new LinkedHashMap<>();
        for (Activity activity : owned) {
            activityMap.put(activity.getId(), activity);
        }
        if (!enrollMap.isEmpty()) {
            for (Activity activity : activityRepository.findAllById(enrollMap.keySet())) {
                activityMap.putIfAbsent(activity.getId(), activity);
            }
        }
        if (activityMap.isEmpty()) {
            return List.of();
        }
        Set<Long> creatorIds = activityMap.values().stream()
                .map(Activity::getCreatorId).filter(java.util.Objects::nonNull).collect(Collectors.toSet());
        Map<Long, User> creators = userRepository.findAllById(creatorIds).stream()
                .collect(Collectors.toMap(User::getId, Function.identity(), (a, b) -> a));
        Set<Long> evaluatedIds = evaluationRepository.findByUserIdOrderByCreateTimeDesc(me).stream()
                .map(Evaluation::getActivityId).collect(Collectors.toSet());
        List<Map<String, Object>> result = new ArrayList<>(activityMap.size());
        for (Activity activity : activityMap.values()) {
            Enrollment enrollment = enrollMap.get(activity.getId());
            boolean owner = me.equals(activity.getCreatorId());
            if (!owner && enrollment == null) {
                continue;
            }
            User creator = creators.get(activity.getCreatorId());
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("activityId", activity.getId());
            item.put("title", activity.getTitle());
            item.put("cover", activity.getCover());
            item.put("category", activity.getCategory());
            item.put("categories", Dtos.categoryList(activity.getCategories()));
            item.put("creatorId", activity.getCreatorId());
            item.put("creatorName", creator == null ? "" : creator.getName());
            item.put("startTime", Dtos.fmt(activity.getStartTime()));
            item.put("endTime", Dtos.fmt(activity.getEndTime()));
            item.put("signupDeadline", Dtos.fmt(activity.getSignupDeadline()));
            item.put("location", activity.getLocation());
            item.put("points", activity.getPoints() == null ? 0 : activity.getPoints());
            item.put("displayStatus", Dtos.displayStatus(activity, now));
            item.put("phase", phase(activity, now));
            item.put("needSignin", Boolean.TRUE.equals(activity.getNeedSignin()));
            item.put("signinType", "qr".equals(activity.getSigninType()) ? "qr" : "code");
            item.put("role", owner ? "owner" : "participant");
            item.put("signupCount", enrollmentRepository.countByActivityIdAndStatusNot(activity.getId(), "cancelled"));
            if (owner) {
                item.put("signinCode", activity.getSigninCode());
            }
            item.put("enrollStatus", enrollment == null ? null : enrollment.getStatus());
            item.put("makeupStatus", enrollment == null ? null : enrollment.getMakeupStatus());
            item.put("signinTime", enrollment == null ? null : Dtos.fmt(enrollment.getSigninTime()));
            item.put("evaluated", evaluatedIds.contains(activity.getId()));
            result.add(item);
        }
        result.sort((a, b) -> {
            boolean fa = "finished".equals(a.get("phase"));
            boolean fb = "finished".equals(b.get("phase"));
            if (fa != fb) return fa ? 1 : -1;
            if (fa) return String.valueOf(b.get("endTime")).compareTo(String.valueOf(a.get("endTime")));
            return String.valueOf(a.get("startTime")).compareTo(String.valueOf(b.get("startTime")));
        });
        return result;
    }

    /** 统一列表的四状态筛选口径：活动开始前=待开展，开始~结束=进行中，结束后=已结束 */
    private static String phase(Activity activity, LocalDateTime now) {
        if (activity.getStartTime() != null && now.isBefore(activity.getStartTime())) return "pending";
        if (activity.getEndTime() != null && now.isAfter(activity.getEndTime())) return "finished";
        return "ongoing";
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
            Set<Long> blockedUserIds = new HashSet<>(userBlockRepository.findBlockedUserIds(loginUser.id()));
            List<Post> posts = postRepository.findAllById(postIds).stream()
                    .filter(post -> !blockedUserIds.contains(post.getUserId()))
                    .toList();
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
            if ("post".equals(favorite.getTargetType()) && !postMap.containsKey(favorite.getTargetId())) {
                continue;
            }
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
        result.put("activities", myActivities().size());
        result.put("favorites", favoriteRepository.countByUserId(loginUser.id()));
        result.put("notifications", notificationRepository.countByUserId(loginUser.id()));
        result.put("unreadMessages", messageRepository.countUnread(loginUser.id()));
        result.put("unreadNotifications", notificationRepository.countByUserIdAndReadFlagFalse(loginUser.id()));
        result.put("points", user == null ? 0 : (user.getPoints() == null ? 0 : user.getPoints()));
        result.put("pendingPosts", "admin".equals(loginUser.role())
                ? postRepository.countByStatus("pending") : 0);
        return result;
    }
}
