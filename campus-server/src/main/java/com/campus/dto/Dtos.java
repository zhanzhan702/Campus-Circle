package com.campus.dto;

import com.campus.entity.Activity;
import com.campus.entity.ActivityCategory;
import com.campus.entity.Announcement;
import com.campus.entity.Conversation;
import com.campus.entity.Enrollment;
import com.campus.entity.Evaluation;
import com.campus.entity.Message;
import com.campus.entity.Notification;
import com.campus.entity.Post;
import com.campus.entity.PostComment;
import com.campus.entity.Topic;
import com.campus.entity.User;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 实体 -&gt; 接口 JSON 结构的统一映射，字段名严格遵循 API.md（不可修改）。
 */
public final class Dtos {

    /** 接口统一时间格式：yyyy-MM-dd HH:mm:ss */
    public static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private Dtos() {
    }

    public static String fmt(LocalDateTime time) {
        return time == null ? null : TIME_FORMATTER.format(time);
    }

    public static List<String> splitImages(String images) {
        if (images == null || images.isBlank()) {
            return new ArrayList<>();
        }
        return Arrays.stream(images.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
    }

    private static int zero(Integer value) {
        return value == null ? 0 : value;
    }

    // ------------------------------------------------------------------ 用户

    /** 完整用户（登录 / me / 资料） */
    public static Map<String, Object> userFull(User user) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", user.getId());
        map.put("account", user.getAccount());
        map.put("name", user.getName());
        map.put("role", user.getRole());
        map.put("college", user.getCollege());
        map.put("className", user.getClassName());
        map.put("bio", user.getBio());
        map.put("avatarColor", user.getAvatarColor());
        map.put("points", zero(user.getPoints()));
        map.put("status", user.getStatus());
        return map;
    }

    /** 极简用户（会话 otherUser 等） */
    public static Map<String, Object> userBrief(User user) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", user.getId());
        map.put("name", user.getName());
        map.put("avatarColor", user.getAvatarColor());
        return map;
    }

    /** 动态 / 评论中的用户 */
    public static Map<String, Object> userWithClass(User user) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", user.getId());
        map.put("name", user.getName());
        map.put("avatarColor", user.getAvatarColor());
        map.put("college", user.getCollege());
        map.put("className", user.getClassName());
        return map;
    }

    /** GET /api/users/{id} 公开资料 */
    public static Map<String, Object> userProfile(User user, long postCount) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", user.getId());
        map.put("account", user.getAccount());
        map.put("name", user.getName());
        map.put("role", user.getRole());
        map.put("college", user.getCollege());
        map.put("className", user.getClassName());
        map.put("bio", user.getBio());
        map.put("avatarColor", user.getAvatarColor());
        map.put("points", zero(user.getPoints()));
        map.put("postCount", postCount);
        return map;
    }

    // ------------------------------------------------------------------ 动态

    public static List<Map<String, Object>> topicList(Collection<Topic> topics) {
        List<Map<String, Object>> result = new ArrayList<>();
        if (topics == null) {
            return result;
        }
        List<Topic> sorted = new ArrayList<>(topics);
        sorted.sort(Comparator.comparing(Topic::getId));
        for (Topic topic : sorted) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", topic.getId());
            item.put("name", topic.getName());
            result.add(item);
        }
        return result;
    }

    public static List<Map<String, Object>> categoryList(Collection<ActivityCategory> categories) {
        List<Map<String, Object>> result = new ArrayList<>();
        if (categories == null) {
            return result;
        }
        List<ActivityCategory> sorted = new ArrayList<>(categories);
        sorted.sort(Comparator.comparing(ActivityCategory::getId));
        for (ActivityCategory category : sorted) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", category.getId());
            item.put("name", category.getName());
            result.add(item);
        }
        return result;
    }

    public static Map<String, Object> post(Post post, User author, boolean liked, boolean favorited, Long currentUserId) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", post.getId());
        map.put("content", post.getContent());
        map.put("images", splitImages(post.getImages()));
        map.put("topic", post.getTopic() == null || post.getTopic().isBlank() ? null : post.getTopic());
        map.put("topics", topicList(post.getTopics()));
        map.put("type", post.getType());
        map.put("status", post.getStatus());
        map.put("likeCount", zero(post.getLikeCount()));
        map.put("commentCount", zero(post.getCommentCount()));
        map.put("favoriteCount", zero(post.getFavoriteCount()));
        map.put("viewCount", zero(post.getViewCount()));
        map.put("createTime", fmt(post.getCreateTime()));
        map.put("liked", liked);
        map.put("favorited", favorited);
        map.put("isMine", currentUserId != null && currentUserId.equals(post.getUserId()));
        map.put("user", author == null ? null : userWithClass(author));
        return map;
    }

    public static Map<String, Object> comment(PostComment comment, User author, boolean liked,
                                              PostComment parent, User parentAuthor, Long currentUserId) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", comment.getId());
        map.put("content", comment.getContent());
        map.put("likeCount", zero(comment.getLikeCount()));
        map.put("liked", liked);
        map.put("isMine", currentUserId != null && currentUserId.equals(comment.getUserId()));
        map.put("parentId", comment.getParentId());
        Map<String, Object> replyTo = null;
        if (parent != null && parentAuthor != null) {
            replyTo = new LinkedHashMap<>();
            replyTo.put("id", parentAuthor.getId());
            replyTo.put("name", parentAuthor.getName());
        }
        map.put("replyTo", replyTo);
        map.put("createTime", fmt(comment.getCreateTime()));
        map.put("user", author == null ? null : userBrief(author));
        return map;
    }

    // ------------------------------------------------------------------ 活动

    /** 活动展示状态：signup 报名中 / ongoing 进行中 / finished 已结束 / closed 报名截止 */
    public static String displayStatus(Activity activity, LocalDateTime now) {
        if ("closed".equals(activity.getStatus())) {
            return "closed";
        }
        LocalDateTime end = activity.getEndTime();
        LocalDateTime start = activity.getStartTime();
        if (end != null && now.isAfter(end)) {
            return "finished";
        }
        if (start != null && now.isBefore(start)) {
            LocalDateTime deadline = activity.getSignupDeadline();
            if (deadline != null && now.isAfter(deadline)) {
                return "closed";
            }
            return "signup";
        }
        return "ongoing";
    }

    private static void putActivityBase(Map<String, Object> map, Activity activity, long signupCount, long likeCount) {
        map.put("id", activity.getId());
        map.put("title", activity.getTitle());
        map.put("cover", activity.getCover());
        map.put("intro", activity.getIntro());
        map.put("category", activity.getCategory());
        map.put("categories", categoryList(activity.getCategories()));
        map.put("location", activity.getLocation());
        map.put("startTime", fmt(activity.getStartTime()));
        map.put("endTime", fmt(activity.getEndTime()));
        map.put("signupDeadline", fmt(activity.getSignupDeadline()));
        map.put("maxParticipants", zero(activity.getMaxParticipants()));
        map.put("points", zero(activity.getPoints()));
        map.put("needSignin", Boolean.TRUE.equals(activity.getNeedSignin()));
        map.put("signinType", "qr".equals(activity.getSigninType()) ? "qr" : "code");
        map.put("displayStatus", displayStatus(activity, LocalDateTime.now()));
        map.put("signupCount", signupCount);
        map.put("likeCount", likeCount);
        map.put("status", activity.getStatus());
        map.put("creatorId", activity.getCreatorId());
    }

    /** 活动列表项 */
    public static Map<String, Object> activityListItem(Activity activity, long signupCount, long likeCount) {
        Map<String, Object> map = new LinkedHashMap<>();
        putActivityBase(map, activity, signupCount, likeCount);
        return map;
    }

    /** 活动详情 */
    public static Map<String, Object> activityDetail(Activity activity, User creator, long signupCount, long likeCount,
                                                     boolean liked, boolean enrolled, boolean favorited,
                                                     Enrollment enrollment, Double averageScore) {
        Map<String, Object> map = new LinkedHashMap<>();
        putActivityBase(map, activity, signupCount, likeCount);
        map.put("content", activity.getContent());
        map.put("images", activity.getCover() == null || activity.getCover().isBlank()
                ? new ArrayList<String>() : List.of(activity.getCover()));
        map.put("publisher", activity.getPublisher());
        map.put("organizer", activity.getOrganizer());
        map.put("guideName", activity.getGuideName());
        map.put("level", activity.getLevel());
        map.put("signinCode", activity.getSigninCode());
        map.put("viewCount", zero(activity.getViewCount()));
        map.put("liked", liked);
        map.put("enrolled", enrolled);
        map.put("favorited", favorited);
        map.put("enrollment", enrollment == null ? null : enrollment(elEnrollment(enrollment)));
        Map<String, Object> creatorMap = null;
        if (creator != null) {
            creatorMap = new LinkedHashMap<>();
            creatorMap.put("id", creator.getId());
            creatorMap.put("name", creator.getName());
        }
        map.put("creator", creatorMap);
        map.put("averageScore", averageScore);
        return map;
    }

    /** 兼容内部调用的辅助方法（保持单一 map 构造入口） */
    private static Enrollment elEnrollment(Enrollment enrollment) {
        return enrollment;
    }

    public static Map<String, Object> enrollment(Enrollment enrollment) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", enrollment.getId());
        map.put("activityId", enrollment.getActivityId());
        map.put("status", enrollment.getStatus());
        map.put("remark", enrollment.getRemark());
        map.put("signinTime", fmt(enrollment.getSigninTime()));
        map.put("makeupStatus", enrollment.getMakeupStatus());
        map.put("makeupReason", enrollment.getMakeupReason());
        map.put("makeupImage", enrollment.getMakeupImage());
        map.put("makeupTime", fmt(enrollment.getMakeupTime()));
        map.put("makeupReviewTime", fmt(enrollment.getMakeupReviewTime()));
        map.put("createTime", fmt(enrollment.getCreateTime()));
        return map;
    }

    public static Map<String, Object> evaluation(Evaluation evaluation, User user) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", evaluation.getId());
        map.put("activityId", evaluation.getActivityId());
        map.put("userId", evaluation.getUserId());
        map.put("score", evaluation.getScore());
        map.put("content", evaluation.getContent());
        map.put("createTime", fmt(evaluation.getCreateTime()));
        map.put("user", user == null ? null : userBrief(user));
        return map;
    }

    // ------------------------------------------------------------------ 私信

    public static Map<String, Object> conversation(Conversation conversation, User otherUser, int unread) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", conversation.getId());
        map.put("otherUser", otherUser == null ? null : userBrief(otherUser));
        map.put("lastMessage", conversation.getLastMessage());
        map.put("lastTime", fmt(conversation.getLastTime()));
        map.put("unread", unread);
        return map;
    }

    public static Map<String, Object> message(Message message, Long currentUserId) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", message.getId());
        map.put("conversationId", message.getConversationId());
        map.put("fromUserId", message.getFromUserId());
        map.put("toUserId", message.getToUserId());
        map.put("content", message.getContent());
        map.put("type", message.getType());
        map.put("extra", message.getExtra());
        map.put("isRead", Boolean.TRUE.equals(message.getReadFlag()));
        map.put("createTime", fmt(message.getCreateTime()));
        map.put("isMine", currentUserId != null && currentUserId.equals(message.getFromUserId()));
        return map;
    }

    // ------------------------------------------------------------------ 通知 / 公告

    public static Map<String, Object> notification(Notification notification) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", notification.getId());
        map.put("type", notification.getType());
        map.put("title", notification.getTitle());
        map.put("content", notification.getContent());
        map.put("refType", notification.getRefType());
        map.put("refId", notification.getRefId());
        map.put("isRead", Boolean.TRUE.equals(notification.getReadFlag()));
        map.put("createTime", fmt(notification.getCreateTime()));
        return map;
    }

    public static Map<String, Object> announcement(Announcement announcement) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", announcement.getId());
        map.put("title", announcement.getTitle());
        map.put("content", announcement.getContent());
        map.put("image", announcement.getImage());
        map.put("type", announcement.getType());
        map.put("status", announcement.getStatus());
        map.put("createTime", fmt(announcement.getCreateTime()));
        return map;
    }

    // ------------------------------------------------------------------ 分页

    public static Map<String, Object> page(List<?> list, long total, int page, int pageSize) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("list", list);
        map.put("total", total);
        map.put("page", page);
        map.put("pageSize", pageSize);
        return map;
    }
}
