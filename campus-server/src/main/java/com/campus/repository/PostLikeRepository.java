package com.campus.repository;

import com.campus.entity.PostLike;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PostLikeRepository extends JpaRepository<PostLike, Long> {

    Optional<PostLike> findByUserIdAndTargetTypeAndTargetId(Long userId, String targetType, Long targetId);

    List<PostLike> findByUserIdAndTargetType(Long userId, String targetType);

    List<PostLike> findByTargetTypeAndTargetId(String targetType, Long targetId);

    long countByTargetTypeAndTargetId(String targetType, Long targetId);

    void deleteByTargetTypeAndTargetId(String targetType, Long targetId);
}
