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
 * 活动报名记录。
 */
@Entity
@Table(name = "enrollments",
        uniqueConstraints = @UniqueConstraint(name = "uk_enrollments_activity_user",
                columnNames = {"activity_id", "user_id"}),
        indexes = @Index(name = "idx_enrollments_user", columnList = "user_id"))
@Getter
@Setter
@NoArgsConstructor
public class Enrollment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "activity_id", nullable = false)
    private Long activityId;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(length = 500)
    private String remark;

    /** enrolled / cancelled / checked_in */
    @Column(length = 16)
    private String status = "enrolled";

    @Column(name = "signin_time")
    private LocalDateTime signinTime;

    @Column(name = "create_time")
    private LocalDateTime createTime;
}
