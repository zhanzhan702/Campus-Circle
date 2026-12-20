package com.campus.service.seed;

import com.campus.entity.Activity;
import com.campus.entity.ActivityCategory;
import com.campus.entity.Announcement;
import com.campus.entity.Conversation;
import com.campus.entity.Enrollment;
import com.campus.entity.Evaluation;
import com.campus.entity.Favorite;
import com.campus.entity.Message;
import com.campus.entity.Notification;
import com.campus.entity.Post;
import com.campus.entity.PostComment;
import com.campus.entity.PostLike;
import com.campus.entity.Topic;
import com.campus.entity.User;
import com.campus.repository.ActivityRepository;
import com.campus.repository.ActivityCategoryRepository;
import com.campus.repository.AnnouncementRepository;
import com.campus.repository.ConversationRepository;
import com.campus.repository.EnrollmentRepository;
import com.campus.repository.EvaluationRepository;
import com.campus.repository.FavoriteRepository;
import com.campus.repository.MessageRepository;
import com.campus.repository.NotificationRepository;
import com.campus.repository.PostCommentRepository;
import com.campus.repository.PostLikeRepository;
import com.campus.repository.PostRepository;
import com.campus.repository.TopicRepository;
import com.campus.repository.UserRepository;
import com.campus.service.seed.SeedData.ActivitySeed;
import com.campus.service.seed.SeedData.ChatMessageSeed;
import com.campus.service.seed.SeedData.ChatSeed;
import com.campus.service.seed.SeedData.NotificationSeed;
import com.campus.service.seed.SeedData.PostSeed;
import com.campus.service.seed.SeedData.StudentSeed;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * 启动时自动初始化演示数据（已有用户则跳过）。
 *
 * <p>数据量：23 个用户（学生 21 / 教师 1 / 管理员 1）、16 个活动、36 条动态、
 * 每帖 1~5 条评论、若干点赞、4 个会话 13 条私信、通知、4 条公告。</p>
 */
@Component
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true", matchIfMissing = true)
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    /** 所有种子账号统一密码 */
    private static final String DEFAULT_PASSWORD = "123456";

    private static final String[] BIOS = {
            "热爱生活，热爱记录", "努力成为更好的自己", "保持热爱，奔赴山海",
            "今天也要开心呀", "不积跬步无以至千里", "摄影、跑步、读书"
    };

    /** 与旧版一致：演示学生额外补充的第 21 位同学 */
    private static final StudentSeed EXTRA_STUDENT = new StudentSeed(
            "20240121", "顾清越", "计算机与大数据学院", "软件工程2402", 58);

    private final UserRepository userRepository;
    private final PostRepository postRepository;
    private final PostCommentRepository postCommentRepository;
    private final PostLikeRepository postLikeRepository;
    private final FavoriteRepository favoriteRepository;
    private final ActivityRepository activityRepository;
    private final ActivityCategoryRepository activityCategoryRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final EvaluationRepository evaluationRepository;
    private final ConversationRepository conversationRepository;
    private final MessageRepository messageRepository;
    private final NotificationRepository notificationRepository;
    private final AnnouncementRepository announcementRepository;
    private final TopicRepository topicRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(UserRepository userRepository,
                           PostRepository postRepository,
                           PostCommentRepository postCommentRepository,
                           PostLikeRepository postLikeRepository,
                           FavoriteRepository favoriteRepository,
                           ActivityRepository activityRepository,
                           ActivityCategoryRepository activityCategoryRepository,
                           EnrollmentRepository enrollmentRepository,
                           EvaluationRepository evaluationRepository,
                           ConversationRepository conversationRepository,
                           MessageRepository messageRepository,
                           NotificationRepository notificationRepository,
                           AnnouncementRepository announcementRepository,
                           TopicRepository topicRepository,
                           PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.postRepository = postRepository;
        this.postCommentRepository = postCommentRepository;
        this.postLikeRepository = postLikeRepository;
        this.favoriteRepository = favoriteRepository;
        this.activityRepository = activityRepository;
        this.activityCategoryRepository = activityCategoryRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.evaluationRepository = evaluationRepository;
        this.conversationRepository = conversationRepository;
        this.messageRepository = messageRepository;
        this.notificationRepository = notificationRepository;
        this.announcementRepository = announcementRepository;
        this.topicRepository = topicRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.count() > 0) {
            log.info("检测到数据库已有用户数据，跳过种子数据初始化");
            return;
        }
        log.info("开始初始化校园圈演示数据 ...");
        long start = System.currentTimeMillis();
        seed();
        log.info("演示数据初始化完成，用时 {} ms", System.currentTimeMillis() - start);
    }

    // ================================================================== 主流程

    private void seed() {
        LocalDateTime now = LocalDateTime.now();
        Random random = new Random(20261204L);
        String encodedPassword = passwordEncoder.encode(DEFAULT_PASSWORD);

        // ---------------- 用户 ----------------
        User admin = newUser("admin", "管理员", "admin", "信息中心", "平台管理",
                "校园圈平台管理员", "#ef4444", 0, encodedPassword);
        User teacher = newUser("teacher", "陈思远", "teacher", "计算机与大数据学院", "团委",
                "校园活动指导老师", "#2f6fed", 0, encodedPassword);
        List<User> studentUsers = new ArrayList<>();
        for (int i = 0; i < SeedData.STUDENTS.size(); i++) {
            StudentSeed seed = SeedData.STUDENTS.get(i);
            User student = newUser(seed.account(), seed.name(), "student", seed.college(),
                    seed.className(), BIOS[i % BIOS.length],
                    SeedData.AVATAR_COLORS.get(i % SeedData.AVATAR_COLORS.size()), seed.points(),
                    encodedPassword);
            studentUsers.add(student);
        }
        studentUsers.add(newUser(EXTRA_STUDENT.account(), EXTRA_STUDENT.name(), "student",
                EXTRA_STUDENT.college(), EXTRA_STUDENT.className(),
                BIOS[studentUsers.size() % BIOS.length],
                SeedData.AVATAR_COLORS.get(studentUsers.size() % SeedData.AVATAR_COLORS.size()),
                EXTRA_STUDENT.points(), encodedPassword));

        List<User> allUsers = new ArrayList<>();
        allUsers.add(admin);
        allUsers.add(teacher);
        allUsers.addAll(studentUsers);
        userRepository.saveAll(allUsers);

        User demo = studentUsers.get(0);
        Map<String, User> userByAccount = new LinkedHashMap<>();
        for (User user : allUsers) {
            userByAccount.put(user.getAccount(), user);
        }
        // 36 条动态的作者池：与旧版一致，使用 STUDENTS 的 20 个学生
        List<User> postAuthors = studentUsers.subList(0, Math.min(20, studentUsers.size()));
        log.info("用户写入完成：{} 个（学生 {}）", allUsers.size(), studentUsers.size());

        // ---------------- 话题 / 活动分类字典（多对多） ----------------
        List<Topic> topicList = new ArrayList<>();
        Map<String, Topic> topicByName = new LinkedHashMap<>();
        for (String name : SeedData.TOPICS) {
            Topic topic = new Topic();
            topic.setName(name);
            topicList.add(topic);
            topicByName.put(name, topic);
        }
        topicRepository.saveAll(topicList);
        Set<String> categoryNames = new LinkedHashSet<>(SeedData.ACTIVITY_CATEGORIES);
        for (ActivitySeed seed : SeedData.ACTIVITIES) {
            categoryNames.add(seed.category());
        }
        List<ActivityCategory> categoryList = new ArrayList<>();
        Map<String, ActivityCategory> categoryByName = new LinkedHashMap<>();
        for (String name : categoryNames) {
            ActivityCategory category = new ActivityCategory();
            category.setName(name);
            categoryList.add(category);
            categoryByName.put(name, category);
        }
        activityCategoryRepository.saveAll(categoryList);
        // 给部分种子活动补充第二个分类，体现多对多（与 sql/init.sql 迁移数据一致）
        Map<String, List<String>> extraActivityCategories = Map.of(
                "校园歌手大赛", List.of("社团风采"),
                "程序设计竞赛校赛", List.of("实践实习"),
                "社团招新嘉年华", List.of("文体活动"),
                "乡村支教志愿服务", List.of("实践实习"),
                "职业规划与求职沙龙", List.of("学术讲座"),
                "春季校园植树劳动实践", List.of("志愿服务"));

        // ---------------- 活动 ----------------
        List<Activity> activities = new ArrayList<>();
        for (int i = 0; i < SeedData.ACTIVITIES.size(); i++) {
            ActivitySeed seed = SeedData.ACTIVITIES.get(i);
            Activity activity = new Activity();
            activity.setTitle(seed.title());
            activity.setCover(seed.cover());
            activity.setIntro(seed.intro());
            activity.setContent(seed.content());
            activity.setCategory(seed.category());
            Set<ActivityCategory> activityCategories = new LinkedHashSet<>();
            activityCategories.add(categoryByName.get(seed.category()));
            for (String extraName : extraActivityCategories.getOrDefault(seed.title(), List.of())) {
                ActivityCategory extra = categoryByName.get(extraName);
                if (extra != null) activityCategories.add(extra);
            }
            activity.setCategories(activityCategories);
            activity.setLocation(seed.location());
            activity.setPublisher(seed.publisher());
            activity.setOrganizer(seed.organizer());
            activity.setGuideName(seed.guideName());
            activity.setLevel(seed.level());
            LocalDateTime startTime = dateOffset(seed.startDay(), seed.startHour(), seed.startMinute());
            LocalDateTime endTime = dateOffset(seed.endDay(), seed.endHour(), seed.endMinute());
            activity.setStartTime(startTime);
            activity.setEndTime(endTime);
            activity.setSignupDeadline(dateOffset(seed.deadlineDay(), seed.deadlineHour(), seed.deadlineMinute()));
            activity.setMaxParticipants(seed.maxParticipants());
            activity.setPoints(seed.points());
            activity.setNeedSignin(seed.needSignin());
            activity.setSigninCode(seed.signinCode());
            activity.setStatus(endTime.isBefore(now) ? "finished" : "published");
            activity.setViewCount(120 + i * 37);
            activity.setCreatorId(teacher.getId());
            activity.setCreateTime(dateOffset(-(10 + i), 10, 0));
            activities.add(activity);
        }
        activityRepository.saveAll(activities);
        log.info("活动写入完成：{} 个", activities.size());

        // ---------------- 动态 ----------------
        List<Post> posts = new ArrayList<>();
        for (PostSeed seed : SeedData.POSTS) {
            Post post = new Post();
            User author = postAuthors.get((seed.userIndex() - 1) % postAuthors.size());
            post.setUserId(author.getId());
            post.setContent(seed.content());
            post.setImages(String.join(",", seed.images()));
            post.setTopic(seed.topic());
            Topic postTopic = topicByName.get(seed.topic());
            if (postTopic != null) {
                Set<Topic> postTopics = new LinkedHashSet<>();
                postTopics.add(postTopic);
                post.setTopics(postTopics);
            }
            post.setType(seed.type());
            post.setStatus("approved");
            post.setLikeCount(0);
            post.setCommentCount(0);
            post.setFavoriteCount(0);
            post.setViewCount(seed.viewBase());
            post.setCreateTime(hoursAgo(seed.hoursAgo()));
            posts.add(post);
        }
        postRepository.saveAll(posts);
        log.info("动态写入完成：{} 条", posts.size());

        // ---------------- 动态点赞 ----------------
        List<Long> allStudentIds = studentUsers.stream().map(User::getId).toList();
        List<PostLike> postLikes = new ArrayList<>();
        for (int i = 0; i < posts.size(); i++) {
            Post post = posts.get(i);
            PostSeed seed = SeedData.POSTS.get(i);
            List<Long> candidates = allStudentIds.stream()
                    .filter(id -> !id.equals(post.getUserId()))
                    .toList();
            Set<Long> picked = new LinkedHashSet<>();
            int target = (int) Math.min(candidates.size(), seed.likeBase());
            while (picked.size() < target) {
                picked.add(candidates.get(random.nextInt(candidates.size())));
            }
            for (Long userId : picked) {
                postLikes.add(newLike(userId, "post", post.getId(), hoursAgo(seed.hoursAgo() - 0.5)));
            }
            post.setLikeCount(picked.size());
        }
        postLikeRepository.saveAll(postLikes);

        // ---------------- 动态评论 + 评论点赞 ----------------
        List<PostComment> comments = new ArrayList<>();
        Map<Long, Integer> commentCountByPost = new HashMap<>();
        for (int i = 0; i < posts.size(); i++) {
            Post post = posts.get(i);
            PostSeed seed = SeedData.POSTS.get(i);
            int count = 1 + random.nextInt(5);
            List<PostComment> mainComments = new ArrayList<>();
            for (int k = 0; k < count; k++) {
                User author = studentUsers.get(random.nextInt(studentUsers.size()));
                PostComment comment = new PostComment();
                comment.setPostId(post.getId());
                comment.setUserId(author.getId());
                comment.setParentId(null);
                comment.setContent(SeedData.COMMENT_TEXTS.get((i * 3 + k) % SeedData.COMMENT_TEXTS.size()));
                comment.setLikeCount(0);
                comment.setCreateTime(hoursAgo(Math.max(0.2, seed.hoursAgo() - 1 - k * 0.5)));
                mainComments.add(comment);
            }
            postCommentRepository.saveAll(mainComments);
            comments.addAll(mainComments);
            int created = mainComments.size();
            // 一半左右的动态带一条作者回复
            if (!mainComments.isEmpty() && random.nextDouble() < 0.5) {
                PostComment reply = new PostComment();
                reply.setPostId(post.getId());
                reply.setUserId(post.getUserId());
                reply.setParentId(mainComments.get(0).getId());
                reply.setContent("谢谢支持～");
                reply.setLikeCount(0);
                reply.setCreateTime(hoursAgo(Math.max(0.1, seed.hoursAgo() - 2)));
                postCommentRepository.save(reply);
                comments.add(reply);
                created++;
            }
            commentCountByPost.put(post.getId(), created);
        }

        List<PostLike> commentLikes = new ArrayList<>();
        for (PostComment comment : comments) {
            int likeCount = random.nextInt(6);
            List<Long> candidates = allStudentIds.stream()
                    .filter(id -> !id.equals(comment.getUserId()))
                    .toList();
            Set<Long> picked = new LinkedHashSet<>();
            int target = Math.min(candidates.size(), likeCount);
            while (picked.size() < target) {
                picked.add(candidates.get(random.nextInt(candidates.size())));
            }
            for (Long userId : picked) {
                commentLikes.add(newLike(userId, "comment", comment.getId(), hoursAgo(1 + random.nextInt(40))));
            }
            comment.setLikeCount(picked.size());
        }
        postLikeRepository.saveAll(commentLikes);
        postCommentRepository.saveAll(comments);

        for (Post post : posts) {
            post.setCommentCount(commentCountByPost.getOrDefault(post.getId(), 0));
        }
        postRepository.saveAll(posts);

        // ---------------- 我的收藏（演示学生） ----------------
        List<Favorite> favorites = new ArrayList<>();
        int[] favoritePostIndexes = {2, 4, 7};
        for (int index : favoritePostIndexes) {
            Post post = posts.get(index);
            favorites.add(newFavorite(demo.getId(), "post", post.getId(), hoursAgo(6 + index)));
            post.setFavoriteCount(post.getFavoriteCount() + 1);
        }
        int[] favoriteActivityIndexes = {0, 5};
        for (int index : favoriteActivityIndexes) {
            Activity activity = activities.get(index);
            favorites.add(newFavorite(demo.getId(), "activity", activity.getId(), hoursAgo(8 + index)));
        }
        favoriteRepository.saveAll(favorites);
        postRepository.saveAll(posts);

        // ---------------- 报名（演示学生 4 个 + 其他学生若干） ----------------
        List<Enrollment> enrollments = new ArrayList<>();
        // 演示学生：3 个报名中 + 1 个已签到（已结束活动，可评价）
        enrollments.add(newEnrollment(activities.get(0), demo, "enrolled", null, dateOffset(-6, 9, 0)));
        enrollments.add(newEnrollment(activities.get(1), demo, "enrolled", null, dateOffset(-5, 9, 0)));
        enrollments.add(newEnrollment(activities.get(3), demo, "enrolled", null, dateOffset(-4, 9, 0)));
        Activity finishedActivity = activities.get(10);
        enrollments.add(newEnrollment(finishedActivity, demo, "checked_in",
                dateOffset(SeedData.ACTIVITIES.get(10).startDay(), 8, 30), dateOffset(-7, 9, 0)));

        List<User> otherStudents = studentUsers.subList(1, studentUsers.size());
        for (int i = 0; i < activities.size(); i++) {
            Activity activity = activities.get(i);
            ActivitySeed seed = SeedData.ACTIVITIES.get(i);
            int max = seed.maxParticipants();
            int target = max > 0 ? Math.min(max, 8 + random.nextInt(28)) : 15 + random.nextInt(22);
            Set<Long> picked = new LinkedHashSet<>();
            while (picked.size() < Math.min(target, otherStudents.size())) {
                picked.add(otherStudents.get(random.nextInt(otherStudents.size())).getId());
            }
            boolean finished = activity.getEndTime().isBefore(now);
            for (Long userId : picked) {
                boolean checkedIn = finished || random.nextDouble() < 0.12;
                User user = userRepository.findById(userId).orElseThrow();
                enrollments.add(newEnrollment(activity, user,
                        checkedIn ? "checked_in" : "enrolled",
                        checkedIn ? dateOffset(seed.startDay(), 8, 30) : null,
                        hoursAgo(24 * (5 + (i % 5)))));
            }
        }
        enrollmentRepository.saveAll(enrollments);
        log.info("报名记录写入完成：{} 条", enrollments.size());

        // ---------------- 评价（演示学生对已结束活动） ----------------
        Evaluation evaluation = new Evaluation();
        evaluation.setActivityId(finishedActivity.getId());
        evaluation.setUserId(demo.getId());
        evaluation.setScore(5);
        evaluation.setContent("图书馆整理志愿服务很有意义，老师很耐心，服务时长也计入志愿时长，收获很多。");
        evaluation.setCreateTime(hoursAgo(24 * 4));
        evaluationRepository.save(evaluation);
        // 其他学生对已结束活动的少量评价
        List<Evaluation> otherEvaluations = new ArrayList<>();
        int[][] extraEvaluations = {{10, 1, 4}, {10, 2, 5}, {11, 3, 4}, {13, 4, 5}};
        for (int[] item : extraEvaluations) {
            User student = studentUsers.get(item[1]);
            Evaluation extra = new Evaluation();
            extra.setActivityId(activities.get(item[0]).getId());
            extra.setUserId(student.getId());
            extra.setScore(item[2]);
            extra.setContent("活动组织得不错，希望以后能多举办类似活动。");
            extra.setCreateTime(hoursAgo(24 * 5));
            otherEvaluations.add(extra);
        }
        evaluationRepository.saveAll(otherEvaluations);

        // ---------------- 私信会话 ----------------
        List<Conversation> conversations = new ArrayList<>();
        List<Message> messages = new ArrayList<>();
        int unreadMessageCount = 0;
        for (int chatIndex = 0; chatIndex < SeedData.CHATS.size(); chatIndex++) {
            ChatSeed chat = SeedData.CHATS.get(chatIndex);
            User other = userByAccount.get(chat.otherAccount());
            long a = Math.min(demo.getId(), other.getId());
            long b = Math.max(demo.getId(), other.getId());
            Conversation conversation = new Conversation();
            conversation.setUserA(a);
            conversation.setUserB(b);
            conversation.setLastMessage("");
            conversation.setLastTime(hoursAgo(1));
            conversation.setUnreadA(0);
            conversation.setUnreadB(0);
            conversationRepository.save(conversation);

            List<ChatMessageSeed> chatMessages = chat.messages();
            int conversationUnread = 0;
            for (int m = 0; m < chatMessages.size(); m++) {
                ChatMessageSeed seed = chatMessages.get(m);
                Message message = new Message();
                message.setConversationId(conversation.getId());
                message.setFromUserId(seed.fromMe() ? demo.getId() : other.getId());
                message.setToUserId(seed.fromMe() ? other.getId() : demo.getId());
                message.setContent(seed.content());
                message.setType("text");
                message.setExtra(null);
                // 其中 2 条消息未读：第 3、4 个会话的最后一条对方消息
                boolean unread = !seed.fromMe() && m == chatMessages.size() - 1
                        && (chatIndex == 2 || chatIndex == 3);
                message.setReadFlag(!unread);
                message.setCreateTime(hoursAgo(seed.hoursAgo()));
                messages.add(message);
                if (unread) {
                    conversationUnread++;
                    unreadMessageCount++;
                }
                conversation.setLastMessage(seed.content());
                conversation.setLastTime(hoursAgo(seed.hoursAgo()));
            }
            if (demo.getId().equals(conversation.getUserA())) {
                conversation.setUnreadA(conversationUnread);
            } else {
                conversation.setUnreadB(conversationUnread);
            }
            conversationRepository.save(conversation);
            conversations.add(conversation);
        }
        messageRepository.saveAll(messages);
        log.info("私信写入完成：{} 个会话 {} 条消息（{} 条未读）",
                conversations.size(), messages.size(), unreadMessageCount);

        // ---------------- 通知 ----------------
        List<Notification> notifications = new ArrayList<>();
        for (int k = 0; k < SeedData.NOTIFICATIONS.size(); k++) {
            NotificationSeed seed = SeedData.NOTIFICATIONS.get(k);
            Notification notification = new Notification();
            notification.setUserId(demo.getId());
            notification.setType(seed.type());
            notification.setTitle(seed.title());
            notification.setContent(seed.content());
            if (seed.activityIndex() != null) {
                notification.setRefType("activity");
                notification.setRefId(activities.get(seed.activityIndex()).getId());
            } else if (seed.postIndex() != null) {
                notification.setRefType("post");
                notification.setRefId(posts.get(seed.postIndex()).getId());
            }
            notification.setReadFlag(!seed.unread());
            notification.setCreateTime(hoursAgo(2 + k * 3));
            notifications.add(notification);
        }
        // 其他学生少量通知：活动推荐只面向学生，不向教师/管理员推送
        for (User user : allUsers) {
            if (user.getId().equals(demo.getId())) {
                continue;
            }
            if (!"student".equals(user.getRole())) {
                continue;
            }
            Notification notification = new Notification();
            notification.setUserId(user.getId());
            notification.setType("activity");
            notification.setTitle("活动推荐");
            notification.setContent("为你推荐了「程序设计竞赛校赛」，快来报名吧。");
            notification.setRefType("activity");
            notification.setRefId(activities.get(5).getId());
            notification.setReadFlag(false);
            notification.setCreateTime(dateOffset(-2, 9, 0));
            notifications.add(notification);
        }
        Notification teacherNotice = new Notification();
        teacherNotice.setUserId(teacher.getId());
        teacherNotice.setType("activity");
        teacherNotice.setTitle("报名名单更新");
        teacherNotice.setContent("「迎新志愿者招募」有新的同学报名，请及时查看报名名单。");
        teacherNotice.setRefType("activity");
        teacherNotice.setRefId(activities.get(0).getId());
        teacherNotice.setReadFlag(false);
        teacherNotice.setCreateTime(hoursAgo(3));
        notifications.add(teacherNotice);
        Notification adminNotice = new Notification();
        adminNotice.setUserId(admin.getId());
        adminNotice.setType("system");
        adminNotice.setTitle("平台运行正常");
        adminNotice.setContent("校园圈平台今日运行平稳，欢迎发布校园动态与活动。");
        adminNotice.setReadFlag(false);
        adminNotice.setCreateTime(hoursAgo(6));
        notifications.add(adminNotice);
        notificationRepository.saveAll(notifications);
        log.info("通知写入完成：{} 条", notifications.size());

        // ---------------- 公告 / 轮播 ----------------
        List<Announcement> announcements = new ArrayList<>();
        announcements.add(newAnnouncement("校园活动汇", "发现校园里的精彩活动，一键报名参与",
                "/uploads/banner-1.jpg", "banner", dateOffset(-6, 9, 0)));
        announcements.add(newAnnouncement("志愿服务季", "用一小时，温暖一群人，志愿服务季开始啦",
                "/uploads/banner-2.jpg", "banner", dateOffset(-4, 9, 0)));
        announcements.add(newAnnouncement("社团招新", "百团大战即将开启，总有一个社团适合你",
                "/uploads/banner-3.jpg", "banner", dateOffset(-2, 9, 0)));
        announcements.add(newAnnouncement("关于开展 2026 年校园文化节的通知",
                "为丰富校园文化生活，学校将于近期举办校园文化节，包含社团风采展示、校园歌手大赛、"
                        + "摄影展等系列活动，欢迎同学们积极参与，具体安排请关注后续通知。",
                null, "notice", dateOffset(-1, 10, 0)));
        announcementRepository.saveAll(announcements);
        log.info("公告写入完成：{} 条", announcements.size());

        log.info("种子账号：学生 20240101 / teacher / admin，密码均为 {}", DEFAULT_PASSWORD);
    }

    // ================================================================== 构造辅助

    private User newUser(String account, String name, String role, String college, String className,
                         String bio, String avatarColor, int points, String encodedPassword) {
        User user = new User();
        user.setAccount(account);
        user.setPassword(encodedPassword);
        user.setName(name);
        user.setRole(role);
        user.setCollege(college);
        user.setClassName(className);
        user.setBio(bio);
        user.setAvatarColor(avatarColor);
        user.setPoints(points);
        user.setStatus(1);
        user.setCreateTime(LocalDateTime.now().minusDays(30).truncatedTo(ChronoUnit.HOURS));
        return user;
    }

    private PostLike newLike(Long userId, String targetType, Long targetId, LocalDateTime createTime) {
        PostLike like = new PostLike();
        like.setUserId(userId);
        like.setTargetType(targetType);
        like.setTargetId(targetId);
        like.setCreateTime(createTime);
        return like;
    }

    private Favorite newFavorite(Long userId, String targetType, Long targetId, LocalDateTime createTime) {
        Favorite favorite = new Favorite();
        favorite.setUserId(userId);
        favorite.setTargetType(targetType);
        favorite.setTargetId(targetId);
        favorite.setCreateTime(createTime);
        return favorite;
    }

    private Enrollment newEnrollment(Activity activity, User user, String status,
                                     LocalDateTime signinTime, LocalDateTime createTime) {
        Enrollment enrollment = new Enrollment();
        enrollment.setActivityId(activity.getId());
        enrollment.setUserId(user.getId());
        enrollment.setRemark("希望参与，服从安排");
        enrollment.setStatus(status);
        enrollment.setSigninTime(signinTime);
        enrollment.setCreateTime(createTime);
        return enrollment;
    }

    private Announcement newAnnouncement(String title, String content, String image, String type,
                                         LocalDateTime createTime) {
        Announcement announcement = new Announcement();
        announcement.setTitle(title);
        announcement.setContent(content);
        announcement.setImage(image);
        announcement.setType(type);
        announcement.setStatus("published");
        announcement.setCreateTime(createTime);
        return announcement;
    }

    private static LocalDateTime dateOffset(int day, int hour, int minute) {
        return LocalDate.now().plusDays(day).atTime(hour, minute, 0);
    }

    private static LocalDateTime hoursAgo(double hours) {
        return LocalDateTime.now().minusMinutes(Math.round(hours * 60));
    }
}
