package com.campus.service;

import com.campus.common.CurrentUser;
import com.campus.dto.Dtos;
import com.campus.entity.Activity;
import com.campus.entity.Announcement;
import com.campus.entity.Post;
import com.campus.entity.User;
import com.campus.repository.ActivityRepository;
import com.campus.repository.AnnouncementRepository;
import com.campus.repository.EnrollmentRepository;
import com.campus.repository.MessageRepository;
import com.campus.repository.NotificationRepository;
import com.campus.repository.PostLikeRepository;
import com.campus.repository.PostRepository;
import com.campus.repository.UserBlockRepository;
import com.campus.repository.UserRepository;
import com.campus.security.LoginUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 首页聚合：轮播 / 公告 / 近期活动 / 热门动态 / 未读统计。
 */
@Service
public class HomeService {

    private final AnnouncementRepository announcementRepository;
    private final ActivityRepository activityRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final PostRepository postRepository;
    private final PostLikeRepository postLikeRepository;
    private final UserRepository userRepository;
    private final NotificationRepository notificationRepository;
    private final MessageRepository messageRepository;
    private final PostService postService;
    private final UserBlockRepository userBlockRepository;

    public HomeService(AnnouncementRepository announcementRepository,
                       ActivityRepository activityRepository,
                       EnrollmentRepository enrollmentRepository,
                       PostRepository postRepository,
                       PostLikeRepository postLikeRepository,
                       UserRepository userRepository,
                       NotificationRepository notificationRepository,
                       MessageRepository messageRepository,
                       PostService postService,
                       UserBlockRepository userBlockRepository) {
        this.announcementRepository = announcementRepository;
        this.activityRepository = activityRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.postRepository = postRepository;
        this.postLikeRepository = postLikeRepository;
        this.userRepository = userRepository;
        this.notificationRepository = notificationRepository;
        this.messageRepository = messageRepository;
        this.postService = postService;
        this.userBlockRepository = userBlockRepository;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> home() {
        LoginUser loginUser = CurrentUser.require();
        LocalDateTime now = LocalDateTime.now();

        List<Activity> upcoming = activityRepository
                .findTop4ByStatusAndEndTimeAfterOrderByStartTimeAsc("published", now);
        List<Map<String, Object>> activities = new ArrayList<>(upcoming.size());
        for (Activity activity : upcoming) {
            activities.add(Dtos.activityListItem(activity,
                    enrollmentRepository.countByActivityIdAndStatusNot(activity.getId(), "cancelled"),
                    postLikeRepository.countByTargetTypeAndTargetId("activity", activity.getId())));
        }

        List<Announcement> bannerAnnouncements = announcementRepository
                .findTop3ByTypeAndStatusOrderByCreateTimeDesc("banner", "published");
        List<Map<String, Object>> banners = new ArrayList<>(bannerAnnouncements.size());
        for (int i = 0; i < bannerAnnouncements.size(); i++) {
            Announcement announcement = bannerAnnouncements.get(i);
            Map<String, Object> banner = new LinkedHashMap<>();
            banner.put("id", announcement.getId());
            banner.put("title", announcement.getTitle());
            banner.put("image", announcement.getImage());
            Long activityId = upcoming.size() > i ? upcoming.get(i).getId() : null;
            banner.put("activityId", activityId);
            banner.put("activity_id", activityId);
            banners.add(banner);
        }

        List<Announcement> noticeAnnouncements = announcementRepository
                .findTop5ByTypeAndStatusOrderByCreateTimeDesc("notice", "published");
        List<Map<String, Object>> notices = new ArrayList<>(noticeAnnouncements.size());
        for (Announcement announcement : noticeAnnouncements) {
            Map<String, Object> notice = new LinkedHashMap<>();
            notice.put("id", announcement.getId());
            notice.put("title", announcement.getTitle());
            notice.put("content", announcement.getContent());
            notice.put("createTime", Dtos.fmt(announcement.getCreateTime()));
            notices.add(notice);
        }

        List<Post> hotPostList = postRepository
                .findTop5ByStatusOrderByLikeCountDescCreateTimeDesc("approved");
        List<Long> blockedUserIds = userBlockRepository.findBlockedUserIds(loginUser.id());
        if (!blockedUserIds.isEmpty()) {
            hotPostList = hotPostList.stream()
                    .filter(post -> !blockedUserIds.contains(post.getUserId()))
                    .toList();
        }
        hotPostList = hotPostList.size() > 3 ? hotPostList.subList(0, 3) : hotPostList;
        List<Map<String, Object>> hotPosts = postService.mapPosts(hotPostList, loginUser.id());

        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("notifications", notificationRepository.countByUserIdAndReadFlagFalse(loginUser.id()));
        stats.put("messages", messageRepository.countUnread(loginUser.id()));

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("banners", banners);
        result.put("notices", notices);
        result.put("activities", activities);
        result.put("hotPosts", hotPosts);
        result.put("stats", stats);
        return result;
    }
}
