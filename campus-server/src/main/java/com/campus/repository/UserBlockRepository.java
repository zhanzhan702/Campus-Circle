package com.campus.repository;

import com.campus.entity.UserBlock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UserBlockRepository extends JpaRepository<UserBlock, Long> {

    List<UserBlock> findByUserIdOrderByCreateTimeDesc(Long userId);

    Optional<UserBlock> findByUserIdAndBlockedUserId(Long userId, Long blockedUserId);

    boolean existsByUserIdAndBlockedUserId(Long userId, Long blockedUserId);

    long countByUserId(Long userId);

    @Query("select b.blockedUserId from UserBlock b where b.userId = :userId")
    List<Long> findBlockedUserIds(@Param("userId") Long userId);
}
