package com.campus.service;

import com.campus.common.ApiException;
import com.campus.common.CurrentUser;
import com.campus.common.Results;
import com.campus.dto.Dtos;
import com.campus.dto.Requests;
import com.campus.entity.Favorite;
import com.campus.entity.Post;
import com.campus.entity.PostComment;
import com.campus.entity.PostLike;
import com.campus.entity.Topic;
import com.campus.entity.User;
import com.campus.repository.FavoriteRepository;
import com.campus.repository.PostCommentRepository;
import com.campus.repository.PostLikeRepository;
import com.campus.repository.PostRepository;
import com.campus.repository.TopicRepository;
import com.campus.repository.UserBlockRepository;
import com.campus.repository.UserRepository;
import com.campus.security.LoginUser;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 动态：列表 / 详情 / 发布 / 点赞 / 收藏 / 评论 / 话题。
 */
@Service
public class PostService {

    private final PostRepository postRepository;
    private final UserRepository userRepository;
    private final PostLikeRepository postLikeRepository;
    private final FavoriteRepository favoriteRepository;
    private final PostCommentRepository postCommentRepository;
    private final NotificationService notificationService;
    private final TopicRepository topicRepository;
    private final UserBlockRepository userBlockRepository;

    public PostService(PostRepository postRepository,
                       UserRepository userRepository,
                       PostLikeRepository postLikeRepository,
                       FavoriteRepository favoriteRepository,
                       PostCommentRepository postCommentRepository,
                       NotificationService notificationService,
                       TopicRepository topicRepository,
                       UserBlockRepository userBlockRepository) {
        this.postRepository = postRepository;
        this.userRepository = userRepository;
        this.postLikeRepository = postLikeRepository;
        this.favoriteRepository = favoriteRepository;
        this.postCommentRepository = postCommentRepository;
        this.notificationService = notificationService;
        this.topicRepository = topicRepository;
        this.userBlockRepository = userBlockRepository;
    }

    private static Long viewerId() {
        LoginUser loginUser = CurrentUser.get();
        return loginUser == null ? 0L : loginUser.id();
    }

    private static String safe(String value) {
        return value == null ? "" : value.trim();
    }

    // ------------------------------------------------------------------ 列表

    @Transactional(readOnly = true)
    public Map<String, Object> list(String topic, String keyword, String type, String sort,
                                    Long userId, String status, int page, int pageSize) {
        int safePage = Math.max(1, page);
        int safeSize = Math.min(Math.max(1, pageSize), 100);
        String effectiveStatus = "approved";
        if (CurrentUser.isAdmin() && status != null && !status.isBlank()) {
            effectiveStatus = status.trim();
        }
        Sort sortOrder = "hot".equalsIgnoreCase(sort)
                ? Sort.by(Sort.Order.desc("likeCount"), Sort.Order.desc("viewCount"), Sort.Order.desc("createTime"))
                : Sort.by(Sort.Order.desc("createTime"), Sort.Order.desc("id"));
        Pageable pageable = PageRequest.of(safePage - 1, safeSize, sortOrder);
        List<Long> blockedUserIds = userBlockRepository.findBlockedUserIds(viewerId());
        if (blockedUserIds.isEmpty()) {
            blockedUserIds = List.of(-1L);
        }
        Page<Post> result = postRepository.search(effectiveStatus, safe(topic), safe(keyword), safe(type),
                userId == null ? 0L : userId, blockedUserIds, pageable);
        return Dtos.page(mapPosts(result.getContent(), viewerId()), result.getTotalElements(), safePage, safeSize);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> myPosts(int page, int pageSize) {
        LoginUser loginUser = CurrentUser.require();
        int safePage = Math.max(1, page);
        int safeSize = Math.min(Math.max(1, pageSize), 100);
        Pageable pageable = PageRequest.of(safePage - 1, safeSize, Sort.by(Sort.Order.desc("createTime")));
        Page<Post> result = postRepository.findByUserIdOrderByCreateTimeDesc(loginUser.id(), pageable);
        return Dtos.page(mapPosts(result.getContent(), loginUser.id()), result.getTotalElements(), safePage, safeSize);
    }

    // ------------------------------------------------------------------ 详情

    @Transactional
    public Map<String, Object> detail(Long id) {
        Post post = getPost(id);
        LoginUser loginUser = CurrentUser.get();
        boolean approved = "approved".equals(post.getStatus());
        boolean owner = loginUser != null && loginUser.id().equals(post.getUserId());
        boolean admin = loginUser != null && "admin".equals(loginUser.role());
        if (!approved && !owner && !admin) {
            throw new ApiException(404, "动态不存在或未通过审核");
        }
        if (loginUser != null && !loginUser.id().equals(post.getUserId())
                && userBlockRepository.existsByUserIdAndBlockedUserId(loginUser.id(), post.getUserId())) {
            throw new ApiException(404, "动态不存在或未通过审核");
        }
        post.setViewCount((post.getViewCount() == null ? 0 : post.getViewCount()) + 1);
        postRepository.save(post);
        return mapPosts(List.of(post), viewerId()).get(0);
    }

    // ------------------------------------------------------------------ 发布

    @Transactional
    public Map<String, Object> create(Requests.PostCreate request) {
        LoginUser loginUser = CurrentUser.require();
        String content = request.content() == null ? "" : request.content().trim();
        if (content.isEmpty()) {
            throw new ApiException(400, "请输入动态内容");
        }
        if (content.length() > 2000) {
            throw new ApiException(400, "动态内容不能超过 2000 字");
        }
        List<String> images = request.images() == null ? List.of() : request.images().stream()
                .filter(s -> s != null && !s.isBlank())
                .limit(9)
                .toList();
        String type = request.type() == null ? "normal" : request.type().trim();
        if (!List.of("normal", "help", "lost").contains(type)) {
            type = "normal";
        }
        Post post = new Post();
        post.setUserId(loginUser.id());
        post.setContent(content);
        post.setImages(String.join(",", images));
        post.setType(type);
        // 话题多对多：优先使用 topicIds；旧客户端只传 topic 字符串时按名称查找/创建并写回兼容字段
        Set<Topic> topicSet = new LinkedHashSet<>();
        if (request.topicIds() != null && !request.topicIds().isEmpty()) {
            for (Long topicId : new LinkedHashSet<>(request.topicIds())) {
                if (topicId == null) continue;
                Topic found = topicRepository.findById(topicId)
                        .orElseThrow(() -> new ApiException(400, "话题不存在"));
                topicSet.add(found);
            }
        } else if (request.topic() != null && !request.topic().isBlank()) {
            String topicName = request.topic().trim();
            Topic found = topicRepository.findByName(topicName).orElseGet(() -> {
                Topic created = new Topic();
                created.setName(topicName);
                return topicRepository.save(created);
            });
            topicSet.add(found);
        }
        post.setTopics(topicSet);
        post.setTopic(topicSet.isEmpty() ? null : topicSet.iterator().next().getName());
        // 学生发布需审核，教师 / 管理员直接通过
        boolean canPublishDirectly = "teacher".equals(loginUser.role()) || "admin".equals(loginUser.role());
        post.setStatus(canPublishDirectly ? "approved" : "pending");
        post.setLikeCount(0);
        post.setCommentCount(0);
        post.setFavoriteCount(0);
        post.setViewCount(0);
        post.setCreateTime(LocalDateTime.now());
        postRepository.save(post);
        return mapPosts(List.of(post), loginUser.id()).get(0);
    }

    // ------------------------------------------------------------------ 点赞 / 收藏

    @Transactional
    public Map<String, Object> toggleLike(Long id) {
        Post post = getPost(id);
        LoginUser loginUser = CurrentUser.require();
        PostLike existing = postLikeRepository
                .findByUserIdAndTargetTypeAndTargetId(loginUser.id(), "post", id).orElse(null);
        boolean liked;
        if (existing != null) {
            postLikeRepository.delete(existing);
            liked = false;
        } else {
            PostLike like = new PostLike();
            like.setUserId(loginUser.id());
            like.setTargetType("post");
            like.setTargetId(id);
            like.setCreateTime(LocalDateTime.now());
            postLikeRepository.save(like);
            liked = true;
        }
        long likeCount = postLikeRepository.countByTargetTypeAndTargetId("post", id);
        post.setLikeCount((int) likeCount);
        postRepository.save(post);
        return Results.of("liked", liked, "likeCount", likeCount);
    }

    @Transactional
    public Map<String, Object> toggleFavorite(Long id) {
        Post post = getPost(id);
        LoginUser loginUser = CurrentUser.require();
        Favorite existing = favoriteRepository
                .findByUserIdAndTargetTypeAndTargetId(loginUser.id(), "post", id).orElse(null);
        boolean favorited;
        if (existing != null) {
            favoriteRepository.delete(existing);
            favorited = false;
        } else {
            Favorite favorite = new Favorite();
            favorite.setUserId(loginUser.id());
            favorite.setTargetType("post");
            favorite.setTargetId(id);
            favorite.setCreateTime(LocalDateTime.now());
            favoriteRepository.save(favorite);
            favorited = true;
        }
        long favoriteCount = favoriteRepository.countByTargetTypeAndTargetId("post", id);
        post.setFavoriteCount((int) favoriteCount);
        postRepository.save(post);
        return Results.of("favorited", favorited, "favoriteCount", favoriteCount);
    }

    // ------------------------------------------------------------------ 评论

    @Transactional(readOnly = true)
    public List<Map<String, Object>> comments(Long postId) {
        getPost(postId);
        List<PostComment> comments = postCommentRepository.findByPostIdOrderByCreateTimeAsc(postId);
        if (comments.isEmpty()) {
            return List.of();
        }
        Set<Long> userIds = comments.stream().map(PostComment::getUserId).collect(Collectors.toSet());
        Map<Long, User> users = loadUsers(userIds);
        Set<Long> likedCommentIds = likedTargetIds(viewerId(), "comment");
        Map<Long, PostComment> parents = new HashMap<>();
        Set<Long> parentIds = comments.stream().map(PostComment::getParentId)
                .filter(java.util.Objects::nonNull).collect(Collectors.toSet());
        if (!parentIds.isEmpty()) {
            for (PostComment parent : postCommentRepository.findAllById(parentIds)) {
                parents.put(parent.getId(), parent);
            }
        }
        Long me = viewerId();
        List<Map<String, Object>> result = new ArrayList<>(comments.size());
        for (PostComment comment : comments) {
            PostComment parent = comment.getParentId() == null ? null : parents.get(comment.getParentId());
            User parentAuthor = parent == null ? null : users.get(parent.getUserId());
            result.add(Dtos.comment(comment, users.get(comment.getUserId()),
                    likedCommentIds.contains(comment.getId()), parent, parentAuthor, me));
        }
        return result;
    }

    @Transactional
    public Map<String, Object> addComment(Long postId, Requests.CommentCreate request) {
        Post post = getPost(postId);
        LoginUser loginUser = CurrentUser.require();
        String content = request.content() == null ? "" : request.content().trim();
        if (content.isEmpty()) {
            throw new ApiException(400, "请输入评论内容");
        }
        if (content.length() > 1000) {
            throw new ApiException(400, "评论内容不能超过 1000 字");
        }
        PostComment parent = null;
        if (request.parentId() != null) {
            parent = postCommentRepository.findById(request.parentId())
                    .filter(c -> c.getPostId().equals(postId))
                    .orElse(null);
        }
        PostComment comment = new PostComment();
        comment.setPostId(postId);
        comment.setUserId(loginUser.id());
        comment.setParentId(parent == null ? null : parent.getId());
        comment.setContent(content);
        comment.setLikeCount(0);
        comment.setCreateTime(LocalDateTime.now());
        postCommentRepository.save(comment);
        post.setCommentCount((int) postCommentRepository.countByPostId(postId));
        postRepository.save(post);
        User me = userRepository.findById(loginUser.id()).orElse(null);
        if (!post.getUserId().equals(loginUser.id())) {
            notificationService.create(post.getUserId(), "social", "收到新的评论",
                    (me == null ? "有同学" : me.getName()) + " 评论了你的动态：" + truncate(content, 60),
                    "post", postId);
        }
        User parentAuthor = null;
        if (parent != null) {
            parentAuthor = userRepository.findById(parent.getUserId()).orElse(null);
        }
        return Dtos.comment(comment, me, false, parent, parentAuthor, loginUser.id());
    }

    @Transactional
    public Map<String, Object> toggleCommentLike(Long commentId) {
        PostComment comment = postCommentRepository.findById(commentId)
                .orElseThrow(() -> new ApiException(404, "评论不存在"));
        LoginUser loginUser = CurrentUser.require();
        PostLike existing = postLikeRepository
                .findByUserIdAndTargetTypeAndTargetId(loginUser.id(), "comment", commentId).orElse(null);
        boolean liked;
        if (existing != null) {
            postLikeRepository.delete(existing);
            liked = false;
        } else {
            PostLike like = new PostLike();
            like.setUserId(loginUser.id());
            like.setTargetType("comment");
            like.setTargetId(commentId);
            like.setCreateTime(LocalDateTime.now());
            postLikeRepository.save(like);
            liked = true;
        }
        long likeCount = postLikeRepository.countByTargetTypeAndTargetId("comment", commentId);
        comment.setLikeCount((int) likeCount);
        postCommentRepository.save(comment);
        return Results.of("liked", liked, "likeCount", likeCount);
    }

    // ------------------------------------------------------------------ 话题

    @Transactional(readOnly = true)
    public List<Map<String, Object>> topics() {
        List<Map<String, Object>> result = new ArrayList<>();
        for (Object[] row : postRepository.countApprovedByTopic()) {
            Map<String, Object> topic = new LinkedHashMap<>();
            topic.put("id", ((Number) row[0]).longValue());
            topic.put("name", row[1]);
            topic.put("postCount", ((Number) row[2]).longValue());
            result.add(topic);
        }
        return result;
    }

    // ------------------------------------------------------------------ 映射辅助（供其它 Service 复用）

    public Post getPost(Long id) {
        return postRepository.findById(id)
                .orElseThrow(() -> new ApiException(404, "动态不存在"));
    }

    public Map<Long, User> loadUsers(Set<Long> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return Map.of();
        }
        return userRepository.findAllById(userIds).stream()
                .collect(Collectors.toMap(User::getId, Function.identity(), (a, b) -> a));
    }

    public Set<Long> likedTargetIds(Long userId, String targetType) {
        if (userId == null || userId == 0L) {
            return Set.of();
        }
        return postLikeRepository.findByUserIdAndTargetType(userId, targetType).stream()
                .map(PostLike::getTargetId)
                .collect(Collectors.toCollection(HashSet::new));
    }

    public Set<Long> favoritedPostIds(Long userId) {
        if (userId == null || userId == 0L) {
            return Set.of();
        }
        return favoriteRepository.findByUserIdAndTargetType(userId, "post").stream()
                .map(Favorite::getTargetId)
                .collect(Collectors.toCollection(HashSet::new));
    }

    public List<Map<String, Object>> mapPosts(List<Post> posts, Long viewerId) {
        if (posts == null || posts.isEmpty()) {
            return List.of();
        }
        Set<Long> authorIds = posts.stream().map(Post::getUserId).collect(Collectors.toSet());
        Map<Long, User> authors = loadUsers(authorIds);
        Set<Long> likedIds = likedTargetIds(viewerId, "post");
        Set<Long> favoriteIds = favoritedPostIds(viewerId);
        List<Map<String, Object>> result = new ArrayList<>(posts.size());
        for (Post post : posts) {
            result.add(Dtos.post(post, authors.get(post.getUserId()),
                    likedIds.contains(post.getId()), favoriteIds.contains(post.getId()), viewerId));
        }
        return result;
    }

    public Map<String, Object> mapPost(Post post, Long viewerId) {
        return mapPosts(List.of(post), viewerId).get(0);
    }

    public Map<String, Object> pagePosts(Page<Post> page, Long viewerId) {
        return Dtos.page(mapPosts(page.getContent(), viewerId), page.getTotalElements(),
                page.getNumber() + 1, page.getSize());
    }

    private static String truncate(String text, int max) {
        if (text == null) {
            return "";
        }
        return text.length() <= max ? text : text.substring(0, max) + "…";
    }
}
