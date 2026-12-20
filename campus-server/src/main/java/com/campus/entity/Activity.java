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
 * 校园活动。
 */
@Entity
@Table(name = "activities", indexes = {
        @Index(name = "idx_activities_status_time", columnList = "status, start_time"),
        @Index(name = "idx_activities_creator", columnList = "creator_id"),
        @Index(name = "idx_activities_category", columnList = "category")
})
@Getter
@Setter
@NoArgsConstructor
public class Activity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(length = 300)
    private String cover;

    @Column(length = 1000)
    private String intro;

    @Column(length = 5000)
    private String content;

    @Column(length = 64)
    private String category;

    /**
     * 多对多活动分类关联（activity_category_rel）。旧 category 字段保留为兼容字段 / 首分类镜像。
     */
    @ManyToMany
    @JoinTable(name = "activity_category_rel",
            joinColumns = @JoinColumn(name = "activity_id"),
            inverseJoinColumns = @JoinColumn(name = "category_id"))
    private Set<ActivityCategory> categories = new LinkedHashSet<>();

    @Column(length = 200)
    private String location;

    @Column(length = 200)
    private String publisher;

    @Column(length = 200)
    private String organizer;

    @Column(name = "guide_name", length = 100)
    private String guideName;

    /** school / college */
    @Column(length = 32)
    private String level;

    @Column(name = "start_time")
    private LocalDateTime startTime;

    @Column(name = "end_time")
    private LocalDateTime endTime;

    @Column(name = "signup_deadline")
    private LocalDateTime signupDeadline;

    /** 0 表示不限人数 */
    @Column(name = "max_participants", nullable = false)
    private Integer maxParticipants = 0;

    @Column(nullable = false)
    private Integer points = 0;

    @Column(name = "need_signin", nullable = false)
    private Boolean needSignin = false;

    @Column(name = "signin_code", length = 16)
    private String signinCode;
    /** 签到方式：code=签到码，qr=二维码 */
    @Column(name = "signin_type", length = 16)
    private String signinType = "code";

    /** published / finished / closed */
    @Column(length = 16)
    private String status = "published";

    @Column(name = "view_count", nullable = false)
    private Integer viewCount = 0;

    @Column(name = "creator_id")
    private Long creatorId;

    @Column(name = "create_time")
    private LocalDateTime createTime;
}
