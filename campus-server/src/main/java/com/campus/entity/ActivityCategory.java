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

/**
 * 活动分类字典。活动与活动分类通过 activity_category_rel 关联表多对多。
 */
@Entity
@Table(name = "activity_categories",
        uniqueConstraints = @UniqueConstraint(name = "uk_activity_categories_name", columnNames = "name"))
@Getter
@Setter
@NoArgsConstructor
public class ActivityCategory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 64)
    private String name;
}
