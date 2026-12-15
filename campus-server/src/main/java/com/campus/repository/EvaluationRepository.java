package com.campus.repository;

import com.campus.entity.Evaluation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EvaluationRepository extends JpaRepository<Evaluation, Long> {

    Optional<Evaluation> findByActivityIdAndUserId(Long activityId, Long userId);

    List<Evaluation> findByActivityIdOrderByCreateTimeDesc(Long activityId);

    void deleteByActivityId(Long activityId);

    List<Evaluation> findByUserIdOrderByCreateTimeDesc(Long userId);

    long countByUserId(Long userId);
}
