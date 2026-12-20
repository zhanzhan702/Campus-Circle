package com.campus.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * 动态（校园广场内容）。
 */
@Entity
@Table(name = "posts", indexes = {
        @Index(name = "idx_posts_status_time", columnList = "status, create_time"),
        @Index(name = "idx_posts_user", columnList = "user_id"),
        @Index(name = "idx_posts_topic", columnList = "topic")
})
@Getter
@Setter
@NoArgsConstructor
public class Post {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(length = 2000)
    private String content;

    /** 多图逗号分隔，如 /uploads/post-01.jpg,/uploads/post-02.jpg */
    @Column(length = 1000)
    private String images;

    @Column(length = 64)
    private String topic;

    /**
     * 多对多话题关联（post_topics）。旧 topic 字段保留为兼容字段 / 首话题镜像。
     */
    @ManyToMany
    @JoinTable(name = "post_topics",
            joinColumns = @JoinColumn(name = "post_id"),
            inverseJoinColumns = @JoinColumn(name = "topic_id"))
    private Set<Topic> topics = new LinkedHashSet<>();

    /** normal / help / lost */
    @Column(length = 16)
    private String type = "normal";

    /** pending / approved / rejected / hidden */
    @Column(length = 16)
    private String status = "pending";

    @Column(name = "like_count", nullable = false)
    private Integer likeCount = 0;

    @Column(name = "comment_count", nullable = false)
    private Integer commentCount = 0;

    @Column(name = "favorite_count", nullable = false)
    private Integer favoriteCount = 0;

    @Column(name = "view_count", nullable = false)
    private Integer viewCount = 0;

    @Column(name = "create_time")
    private LocalDateTime createTime;
}
