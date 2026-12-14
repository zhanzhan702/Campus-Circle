package com.campus.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 用户（学生 / 教师 / 管理员）。
 */
@Entity
@Table(name = "users", uniqueConstraints = @UniqueConstraint(name = "uk_users_account", columnNames = "account"))
@Getter
@Setter
@NoArgsConstructor
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 64)
    private String account;

    /** BCrypt 加密后的密码 */
    @Column(nullable = false, length = 100)
    private String password;

    @Column(nullable = false, length = 64)
    private String name;

    /** student / teacher / admin */
    @Column(nullable = false, length = 16)
    private String role;

    @Column(length = 100)
    private String college;

    @Column(name = "class_name", length = 100)
    private String className;

    @Column(length = 500)
    private String bio;

    @Column(name = "avatar_color", length = 16)
    private String avatarColor;

    @Column(nullable = false)
    private Integer points = 0;

    /** 1 正常 / 0 禁用 */
    @Column(nullable = false)
    private Integer status = 1;

    @Column(name = "create_time")
    private LocalDateTime createTime;
}
