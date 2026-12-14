package com.campus.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 公告 / 首页轮播（type=banner）。
 */
@Entity
@Table(name = "announcements", indexes = @Index(name = "idx_announcements_type", columnList = "type, status"))
@Getter
@Setter
@NoArgsConstructor
public class Announcement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(length = 5000)
    private String content;

    @Column(length = 300)
    private String image;

    /** notice / banner */
    @Column(length = 16)
    private String type = "notice";

    /** published / draft */
    @Column(length = 16)
    private String status = "published";

    @Column(name = "create_time")
    private LocalDateTime createTime;
}
