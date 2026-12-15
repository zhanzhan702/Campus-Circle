package com.campus.repository;

import com.campus.entity.Favorite;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FavoriteRepository extends JpaRepository<Favorite, Long> {

    Optional<Favorite> findByUserIdAndTargetTypeAndTargetId(Long userId, String targetType, Long targetId);

    List<Favorite> findByUserIdOrderByCreateTimeDesc(Long userId);

    List<Favorite> findByUserIdAndTargetType(Long userId, String targetType);

    long countByTargetTypeAndTargetId(String targetType, Long targetId);

    void deleteByTargetTypeAndTargetId(String targetType, Long targetId);

    long countByUserId(Long userId);
}
