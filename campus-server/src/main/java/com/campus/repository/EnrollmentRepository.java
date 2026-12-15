package com.campus.repository;

import com.campus.entity.Enrollment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {

    Optional<Enrollment> findByActivityIdAndUserId(Long activityId, Long userId);

    List<Enrollment> findByActivityIdOrderByCreateTimeAsc(Long activityId);

    List<Enrollment> findByActivityId(Long activityId);

    List<Enrollment> findByUserIdOrderByCreateTimeDesc(Long userId);

    long countByActivityIdAndStatusNot(Long activityId, String status);

    long countByActivityIdAndStatus(Long activityId, String status);

    long countByUserIdAndStatusNot(Long userId, String status);
}
