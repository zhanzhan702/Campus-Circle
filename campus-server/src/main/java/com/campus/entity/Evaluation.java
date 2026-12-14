package com.campus.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 活动评价（只有已签到报名可以评价，每人每活动一条）。
 */
@Entity
@Table(name = "evaluations",
        uniqueConstraints = @UniqueConstraint(name = "uk_evaluations_activity_user",
                columnNames = {"activity_id", "user_id"}),
        indexes = @Index(name = "idx_evaluations_activity", columnList = "activity_id"))
@Getter
@Setter
@NoArgsConstructor
public class Evaluation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "activity_id", nullable = false)
    private Long activityId;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    /** 1 - 5 */
    @Column(nullable = false)
    private Integer score;

    @Column(length = 1000)
    private String content;

    @Column(name = "create_time")
    private LocalDateTime createTime;
}
