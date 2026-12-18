package com.campus.service;

import com.campus.common.ApiException;
import com.campus.common.CurrentUser;
import com.campus.common.Results;
import com.campus.common.Times;
import com.campus.dto.Dtos;
import com.campus.dto.Requests;
import com.campus.entity.Activity;
import com.campus.entity.Enrollment;
import com.campus.entity.Evaluation;
import com.campus.entity.Favorite;
import com.campus.entity.PostLike;
import com.campus.entity.User;
import com.campus.repository.ActivityRepository;
import com.campus.repository.EnrollmentRepository;
import com.campus.repository.EvaluationRepository;
import com.campus.repository.FavoriteRepository;
import com.campus.repository.NotificationRepository;
import com.campus.repository.PostLikeRepository;
import com.campus.repository.UserRepository;
import com.campus.security.LoginUser;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 活动：列表 / 详情 / 发布 / 报名 / 取消 / 签到 / 名单 / 统计 / 评价 / 收藏。
 */
@Service
public class ActivityService {

    private final ActivityRepository activityRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final EvaluationRepository evaluationRepository;
    private final FavoriteRepository favoriteRepository;
    private final UserRepository userRepository;
    private final NotificationRepository notificationRepository;
    private final PostLikeRepository postLikeRepository;
    private final NotificationService notificationService;

    public ActivityService(ActivityRepository activityRepository,
                           EnrollmentRepository enrollmentRepository,
                           EvaluationRepository evaluationRepository,
                           FavoriteRepository favoriteRepository,
                           UserRepository userRepository,
                           NotificationRepository notificationRepository,
                           PostLikeRepository postLikeRepository,
                           NotificationService notificationService) {
        this.activityRepository = activityRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.evaluationRepository = evaluationRepository;
        this.favoriteRepository = favoriteRepository;
        this.userRepository = userRepository;
        this.notificationRepository = notificationRepository;
        this.postLikeRepository = postLikeRepository;
        this.notificationService = notificationService;
    }

    private static Long viewerId() {
        LoginUser loginUser = CurrentUser.get();
        return loginUser == null ? 0L : loginUser.id();
    }

    private static String safe(String value) {
        return value == null ? "" : value.trim();
    }

    public Activity getActivity(Long id) {
        return activityRepository.findById(id)
                .orElseThrow(() -> new ApiException(404, "活动不存在"));
    }

    public long signupCount(Long activityId) {
        return enrollmentRepository.countByActivityIdAndStatusNot(activityId, "cancelled");
    }

    public long likeCount(Long activityId) {
        return postLikeRepository.countByTargetTypeAndTargetId("activity", activityId);
    }

    // ------------------------------------------------------------------ 列表 / 详情

    @Transactional(readOnly = true)
    public Map<String, Object> list(String category, String status, String keyword, Integer mine,
                                    int page, int pageSize) {
        LoginUser loginUser = CurrentUser.get();
        Long mineId = 0L;
        if (mine != null && mine == 1) {
            if (loginUser == null) {
                throw new ApiException(401, "请先登录");
            }
            mineId = loginUser.id();
        }
        int safePage = Math.max(1, page);
        int safeSize = Math.min(Math.max(1, pageSize), 100);
        Pageable pageable = PageRequest.of(safePage - 1, safeSize);
        Page<Activity> result = activityRepository.search(safe(category), safe(status), safe(keyword),
                mineId, LocalDateTime.now(), pageable);
        List<Map<String, Object>> data = new ArrayList<>(result.getNumberOfElements());
        for (Activity activity : result.getContent()) {
            data.add(Dtos.activityListItem(activity, signupCount(activity.getId()), likeCount(activity.getId())));
        }
        return Dtos.page(data, result.getTotalElements(), safePage, safeSize);
    }

    @Transactional
    public Map<String, Object> detail(Long id) {
        Activity activity = getActivity(id);
        activity.setViewCount((activity.getViewCount() == null ? 0 : activity.getViewCount()) + 1);
        activityRepository.save(activity);
        Long me = viewerId();
        Enrollment enrollment = me == 0L ? null
                : enrollmentRepository.findByActivityIdAndUserId(id, me).orElse(null);
        boolean enrolled = enrollment != null && !"cancelled".equals(enrollment.getStatus());
        boolean favorited = me != 0L && favoriteRepository
                .findByUserIdAndTargetTypeAndTargetId(me, "activity", id).isPresent();
        boolean liked = me != 0L && postLikeRepository
                .findByUserIdAndTargetTypeAndTargetId(me, "activity", id).isPresent();
        User creator = activity.getCreatorId() == null ? null
                : userRepository.findById(activity.getCreatorId()).orElse(null);
        List<Evaluation> evaluations = evaluationRepository.findByActivityIdOrderByCreateTimeDesc(id);
        Double averageScore = null;
        if (!evaluations.isEmpty()) {
            double avg = evaluations.stream().mapToInt(Evaluation::getScore).average().orElse(0);
            averageScore = Math.round(avg * 10) / 10.0;
        }
        Map<String, Object> data = Dtos.activityDetail(activity, creator, signupCount(id), likeCount(id), liked, enrolled, favorited,
                enrollment, averageScore);
        data.put("evaluated", me != 0L && evaluationRepository.findByActivityIdAndUserId(id, me).isPresent());
        // 签到码只对活动创建者（教师）与管理员可见，学生查看详情时不返回
        LoginUser loginUser = CurrentUser.get();
        boolean canSeeSigninCode = loginUser != null
                && (CurrentUser.isAdmin() || (activity.getCreatorId() != null && activity.getCreatorId().equals(loginUser.id())));
        if (!canSeeSigninCode) {
            data.put("signinCode", null);
        }
        return data;
    }

    // ------------------------------------------------------------------ 发布

    @Transactional
    public Map<String, Object> create(Requests.ActivityCreate request) {
        LoginUser loginUser = CurrentUser.requireTeacherOrAdmin();
        LocalDateTime startTime = Times.parse(request.startTime(), "开始");
        LocalDateTime endTime = Times.parse(request.endTime(), "结束");
        LocalDateTime deadline = Times.parse(request.signupDeadline(), "报名截止");
        if (startTime == null || endTime == null) {
            throw new ApiException(400, "请填写活动开始与结束时间");
        }
        if (!endTime.isAfter(startTime)) {
            throw new ApiException(400, "活动结束时间必须晚于开始时间");
        }
        Activity activity = new Activity();
        activity.setTitle(request.title().trim());
        activity.setCover(request.cover() == null || request.cover().isBlank()
                ? "/uploads/cover-01.jpg" : request.cover().trim());
        activity.setContent(request.content() == null ? "" : request.content());
        String intro = request.intro();
        if (intro == null || intro.isBlank()) {
            String content = activity.getContent().replace("\n", " ").trim();
            intro = content.length() > 60 ? content.substring(0, 60) + "…" : content;
        }
        activity.setIntro(intro);
        activity.setCategory(request.category() == null || request.category().isBlank()
                ? "校园活动" : request.category().trim());
        activity.setLocation(request.location());
        activity.setPublisher(request.publisher());
        activity.setOrganizer(request.organizer());
        activity.setGuideName(request.guideName());
        activity.setLevel(request.level() == null ? "school" : request.level());
        activity.setStartTime(startTime);
        activity.setEndTime(endTime);
        activity.setSignupDeadline(deadline == null ? startTime : deadline);
        activity.setMaxParticipants(request.maxParticipants() == null ? 0 : Math.max(0, request.maxParticipants()));
        activity.setPoints(request.points() == null ? 0 : Math.max(0, request.points()));
        boolean needSignin = Boolean.TRUE.equals(request.needSignin());
        activity.setNeedSignin(needSignin);
        String signinCode = request.signinCode();
        if (needSignin && (signinCode == null || signinCode.isBlank())) {
            signinCode = String.format("%04d", ThreadLocalRandom.current().nextInt(10000));
        }
        activity.setSigninCode(signinCode == null ? "" : signinCode.trim());
        activity.setSigninType("qr".equalsIgnoreCase(request.signinType() == null ? "" : request.signinType().trim()) ? "qr" : "code");
        activity.setStatus("published");
        activity.setViewCount(0);
        activity.setCreatorId(loginUser.id());
        activity.setCreateTime(LocalDateTime.now());
        activityRepository.save(activity);
        return detail(activity.getId());
    }

    // ------------------------------------------------------------------ 删除活动

    /**
     * 删除活动：仅活动创建教师（或管理员）可删除，且要求报名尚未截止、活动尚未结束。
     * 级联清理：报名、评价、收藏、指向该活动的旧通知；并给已报名学生发送「活动已取消」通知。
     */
    @Transactional
    public Map<String, Object> delete(Long id) {
        LoginUser loginUser = CurrentUser.requireTeacherOrAdmin();
        Activity activity = getActivity(id);
        if (!"admin".equals(loginUser.role())
                && (activity.getCreatorId() == null || !activity.getCreatorId().equals(loginUser.id()))) {
            throw new ApiException(403, "只能删除自己发布的活动");
        }
        LocalDateTime now = LocalDateTime.now();
        if ("closed".equals(activity.getStatus())) {
            throw new ApiException(400, "报名已截止，无法删除该活动");
        }
        if (activity.getSignupDeadline() != null && now.isAfter(activity.getSignupDeadline())) {
            throw new ApiException(400, "报名已截止，无法删除该活动");
        }
        if (activity.getEndTime() != null && now.isAfter(activity.getEndTime())) {
            throw new ApiException(400, "活动已结束，无法删除该活动");
        }

        List<Enrollment> enrollments = enrollmentRepository.findByActivityId(id);
        List<Long> notifyUserIds = enrollments.stream()
                .filter(e -> !"cancelled".equals(e.getStatus()))
                .map(Enrollment::getUserId)
                .distinct()
                .toList();

        evaluationRepository.deleteByActivityId(id);
        enrollmentRepository.deleteAll(enrollments);
        favoriteRepository.deleteByTargetTypeAndTargetId("activity", id);
        postLikeRepository.deleteByTargetTypeAndTargetId("activity", id);
        notificationRepository.deleteByRefTypeAndRefId("activity", id);
        activityRepository.delete(activity);

        String title = activity.getTitle();
        for (Long userId : notifyUserIds) {
            notificationService.create(userId, "activity", "活动已取消",
                    "你报名的活动「" + title + "」已被发布教师取消，报名已自动失效，相关收藏与评价记录也已清除。给你带来不便，敬请谅解。",
                    "activity", null);
        }
        return Results.of("success", true, "id", id, "notified", notifyUserIds.size());
    }

    // ------------------------------------------------------------------ 报名 / 取消

    @Transactional
    public Map<String, Object> enroll(Long id, Requests.Enroll request) {
        LoginUser loginUser = CurrentUser.require();
        Activity activity = getActivity(id);
        LocalDateTime now = LocalDateTime.now();
        if ("closed".equals(activity.getStatus())) {
            throw new ApiException(400, "该活动已关闭报名");
        }
        if (activity.getEndTime() != null && now.isAfter(activity.getEndTime())) {
            throw new ApiException(400, "活动已结束，无法报名");
        }
        if (activity.getSignupDeadline() != null && now.isAfter(activity.getSignupDeadline())) {
            throw new ApiException(400, "报名已截止");
        }
        Enrollment enrollment = enrollmentRepository.findByActivityIdAndUserId(id, loginUser.id()).orElse(null);
        if (enrollment != null && !"cancelled".equals(enrollment.getStatus())) {
            throw new ApiException(400, "你已报名该活动，请勿重复报名");
        }
        long activeCount = enrollmentRepository.countByActivityIdAndStatusNot(id, "cancelled");
        int max = activity.getMaxParticipants() == null ? 0 : activity.getMaxParticipants();
        if (max > 0 && activeCount >= max) {
            throw new ApiException(400, "报名人数已满，下次早点来哦");
        }
        boolean reEnroll = enrollment != null;
        if (!reEnroll) {
            enrollment = new Enrollment();
            enrollment.setActivityId(id);
            enrollment.setUserId(loginUser.id());
            enrollment.setCreateTime(now);
        }
        enrollment.setRemark(request == null || request.remark() == null ? "" : request.remark().trim());
        enrollment.setStatus("enrolled");
        enrollment.setSigninTime(null);
        if (reEnroll) {
            enrollment.setCreateTime(now);
        }
        enrollmentRepository.save(enrollment);
        notificationService.create(loginUser.id(), "activity", "报名成功",
                "你已成功报名「" + activity.getTitle() + "」，活动时间："
                        + Dtos.fmt(activity.getStartTime()) + "，地点：" + activity.getLocation()
                        + "，请准时参加。", "activity", activity.getId());
        return Dtos.enrollment(enrollment);
    }

    @Transactional
    public Map<String, Object> cancel(Long id) {
        LoginUser loginUser = CurrentUser.require();
        Activity activity = getActivity(id);
        Enrollment enrollment = enrollmentRepository.findByActivityIdAndUserId(id, loginUser.id())
                .orElseThrow(() -> new ApiException(404, "未找到报名记录"));
        if ("checked_in".equals(enrollment.getStatus())) {
            throw new ApiException(400, "已签到的活动无法取消报名");
        }
        if ("cancelled".equals(enrollment.getStatus())) {
            throw new ApiException(400, "报名已取消，请勿重复操作");
        }
        if (activity.getSignupDeadline() != null && LocalDateTime.now().isAfter(activity.getSignupDeadline())) {
            throw new ApiException(400, "报名已截止，无法取消报名");
        }
        enrollment.setStatus("cancelled");
        enrollmentRepository.save(enrollment);
        return Results.of("success", true, "status", "cancelled");
    }

    // ------------------------------------------------------------------ 签到

    @Transactional
    public Map<String, Object> checkin(Long id, Requests.Checkin request) {
        LoginUser loginUser = CurrentUser.require();
        Activity activity = getActivity(id);
        Enrollment enrollment = enrollmentRepository.findByActivityIdAndUserId(id, loginUser.id())
                .orElseThrow(() -> new ApiException(400, "请先报名该活动再签到"));
        if ("cancelled".equals(enrollment.getStatus())) {
            throw new ApiException(400, "报名已取消，无法签到");
        }
        if ("checked_in".equals(enrollment.getStatus())) {
            throw new ApiException(400, "你已签到，请勿重复签到");
        }
        LocalDateTime now = LocalDateTime.now();
        if (activity.getStartTime() != null && now.isBefore(activity.getStartTime())) {
            throw new ApiException(400, "签到尚未开始，请在活动开始后签到");
        }
        if (activity.getEndTime() != null && now.isAfter(activity.getEndTime())) {
            throw new ApiException(400, "活动已结束，无法签到");
        }
        String code = request == null || request.code() == null ? "" : request.code().trim();
        if (Boolean.TRUE.equals(activity.getNeedSignin())) {
            if (!code.equals(activity.getSigninCode())) {
                throw new ApiException(400, "签到码错误，请向活动负责人确认");
            }
        }
        enrollment.setStatus("checked_in");
        enrollment.setSigninTime(LocalDateTime.now());
        enrollmentRepository.save(enrollment);

        User user = userRepository.findById(loginUser.id())
                .orElseThrow(() -> new ApiException(404, "用户不存在"));
        int points = activity.getPoints() == null ? 0 : activity.getPoints();
        if (points > 0) {
            user.setPoints((user.getPoints() == null ? 0 : user.getPoints()) + points);
            userRepository.save(user);
        }
        notificationService.create(loginUser.id(), "activity", "签到成功",
                "你已成功签到「" + activity.getTitle() + "」，获得 " + points + " 积分，当前积分 "
                        + user.getPoints() + "。", "activity", activity.getId());
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("success", true);
        result.put("status", "checked_in");
        result.put("points", points);
        result.put("totalPoints", user.getPoints());
        result.put("signinTime", Dtos.fmt(enrollment.getSigninTime()));
        result.put("enrollment", Dtos.enrollment(enrollment));
        return result;
    }

    // ------------------------------------------------------------------ 名单 / 统计

    @Transactional(readOnly = true)
    public List<Map<String, Object>> participants(Long id) {
        CurrentUser.requireTeacherOrAdmin();
        getActivity(id);
        List<Enrollment> enrollments = enrollmentRepository.findByActivityIdOrderByCreateTimeAsc(id).stream()
                .filter(e -> !"cancelled".equals(e.getStatus()))
                .toList();
        Map<Long, User> users = userRepository.findAllById(
                        enrollments.stream().map(Enrollment::getUserId).collect(Collectors.toSet()))
                .stream().collect(Collectors.toMap(User::getId, Function.identity(), (a, b) -> a));
        List<Map<String, Object>> result = new ArrayList<>(enrollments.size());
        for (Enrollment enrollment : enrollments) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", enrollment.getId());
            User user = users.get(enrollment.getUserId());
            item.put("user", user == null ? null : Dtos.userWithClass(user));
            item.put("remark", enrollment.getRemark());
            item.put("status", enrollment.getStatus());
            item.put("signinTime", Dtos.fmt(enrollment.getSigninTime()));
            item.put("createTime", Dtos.fmt(enrollment.getCreateTime()));
            result.add(item);
        }
        return result;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> statistics(Long id) {
        CurrentUser.requireTeacherOrAdmin();
        Activity activity = getActivity(id);
        long signupCount = signupCount(id);
        long checkedInCount = enrollmentRepository.countByActivityIdAndStatus(id, "checked_in");
        long notCheckedCount = Math.max(0, signupCount - checkedInCount);
        int rate = signupCount == 0 ? 0 : (int) Math.round(checkedInCount * 100.0 / signupCount);
        long pointsTotal = checkedInCount * (activity.getPoints() == null ? 0 : activity.getPoints());
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("signupCount", signupCount);
        result.put("checkedInCount", checkedInCount);
        result.put("notCheckedCount", notCheckedCount);
        result.put("rate", rate);
        result.put("pointsTotal", pointsTotal);
        return result;
    }

    // ------------------------------------------------------------------ 评价

    @Transactional
    public Map<String, Object> evaluate(Long id, Requests.Evaluate request) {
        LoginUser loginUser = CurrentUser.require();
        Activity activity = getActivity(id);
        Enrollment enrollment = enrollmentRepository.findByActivityIdAndUserId(id, loginUser.id())
                .orElseThrow(() -> new ApiException(400, "请先报名并签到后再评价"));
        if (!"checked_in".equals(enrollment.getStatus())) {
            throw new ApiException(400, "只有已签到的报名才能评价该活动");
        }
        if (evaluationRepository.findByActivityIdAndUserId(id, loginUser.id()).isPresent()) {
            throw new ApiException(400, "你已评价过该活动");
        }
        if (activity.getEndTime() != null && LocalDateTime.now().isBefore(activity.getEndTime())) {
            throw new ApiException(400, "活动尚未结束，暂不能评价");
        }
        Evaluation evaluation = new Evaluation();
        evaluation.setActivityId(id);
        evaluation.setUserId(loginUser.id());
        evaluation.setScore(request.score());
        evaluation.setContent(request.content() == null ? "" : request.content().trim());
        evaluation.setCreateTime(LocalDateTime.now());
        evaluationRepository.save(evaluation);
        User me = userRepository.findById(loginUser.id()).orElse(null);
        Map<String, Object> result = Dtos.evaluation(evaluation, me);
        result.put("activityTitle", activity.getTitle());
        return result;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> evaluations(Long id) {
        getActivity(id);
        List<Evaluation> evaluations = evaluationRepository.findByActivityIdOrderByCreateTimeDesc(id);
        if (evaluations.isEmpty()) {
            return List.of();
        }
        Map<Long, User> users = userRepository.findAllById(
                        evaluations.stream().map(Evaluation::getUserId).collect(Collectors.toSet()))
                .stream().collect(Collectors.toMap(User::getId, Function.identity(), (a, b) -> a));
        List<Map<String, Object>> result = new ArrayList<>(evaluations.size());
        for (Evaluation evaluation : evaluations) {
            result.add(Dtos.evaluation(evaluation, users.get(evaluation.getUserId())));
        }
        return result;
    }

    // ------------------------------------------------------------------ 点赞 / 收藏

    @Transactional
    public Map<String, Object> toggleLike(Long id) {
        LoginUser loginUser = CurrentUser.require();
        getActivity(id);
        PostLike existing = postLikeRepository
                .findByUserIdAndTargetTypeAndTargetId(loginUser.id(), "activity", id).orElse(null);
        boolean liked;
        if (existing != null) {
            postLikeRepository.delete(existing);
            liked = false;
        } else {
            PostLike like = new PostLike();
            like.setUserId(loginUser.id());
            like.setTargetType("activity");
            like.setTargetId(id);
            like.setCreateTime(LocalDateTime.now());
            postLikeRepository.save(like);
            liked = true;
        }
        return Results.of("liked", liked,
                "likeCount", postLikeRepository.countByTargetTypeAndTargetId("activity", id));
    }

    @Transactional
    public Map<String, Object> toggleFavorite(Long id) {
        LoginUser loginUser = CurrentUser.require();
        getActivity(id);
        Favorite existing = favoriteRepository
                .findByUserIdAndTargetTypeAndTargetId(loginUser.id(), "activity", id).orElse(null);
        boolean favorited;
        if (existing != null) {
            favoriteRepository.delete(existing);
            favorited = false;
        } else {
            Favorite favorite = new Favorite();
            favorite.setUserId(loginUser.id());
            favorite.setTargetType("activity");
            favorite.setTargetId(id);
            favorite.setCreateTime(LocalDateTime.now());
            favoriteRepository.save(favorite);
            favorited = true;
        }
        return Results.of("favorited", favorited,
                "favoriteCount", favoriteRepository.countByTargetTypeAndTargetId("activity", id));
    }
}
