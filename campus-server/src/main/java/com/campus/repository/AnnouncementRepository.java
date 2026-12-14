package com.campus.repository;

import com.campus.entity.Announcement;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AnnouncementRepository extends JpaRepository<Announcement, Long> {

    Page<Announcement> findByStatusOrderByCreateTimeDesc(String status, Pageable pageable);

    Page<Announcement> findByStatusAndTypeOrderByCreateTimeDesc(String status, String type, Pageable pageable);

    Page<Announcement> findByTypeOrderByCreateTimeDesc(String type, Pageable pageable);

    List<Announcement> findTop3ByTypeAndStatusOrderByCreateTimeDesc(String type, String status);

    List<Announcement> findTop5ByTypeAndStatusOrderByCreateTimeDesc(String type, String status);
}
