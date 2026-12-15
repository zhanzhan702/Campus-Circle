package com.campus.repository;

import com.campus.entity.Notification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    Page<Notification> findByUserIdOrderByCreateTimeDesc(Long userId, Pageable pageable);

    Page<Notification> findByUserIdAndTypeOrderByCreateTimeDesc(Long userId, String type, Pageable pageable);

    long countByUserIdAndReadFlagFalse(Long userId);

    long countByUserId(Long userId);

    void deleteByRefTypeAndRefId(String refType, Long refId);

    @Modifying
    @Query("update Notification n set n.readFlag = true where n.userId = :uid and n.readFlag = false")
    int markAllRead(@Param("uid") Long uid);
}
