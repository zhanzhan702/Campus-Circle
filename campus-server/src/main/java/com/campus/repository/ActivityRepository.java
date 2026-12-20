package com.campus.repository;

import com.campus.entity.Activity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface ActivityRepository extends JpaRepository<Activity, Long> {

    Page<Activity> findByCreatorIdOrderByCreateTimeDesc(Long creatorId, Pageable pageable);

    List<Activity> findTop4ByStatusAndEndTimeAfterOrderByStartTimeAsc(String status, LocalDateTime now);

    @Query("""
            select a from Activity a
            where (:category = '' or exists (
                select 1 from Activity a2 join a2.categories c
                where a2.id = a.id and c.name = :category
            ))
              and (:keyword = '' or a.title like concat('%', :keyword, '%')
                   or a.intro like concat('%', :keyword, '%'))
              and (:mineId = 0 or a.creatorId = :mineId)
              and (:status = ''
                   or (:status = 'signup' and a.status = 'published'
                       and a.startTime > :now and a.endTime > :now and a.signupDeadline >= :now)
                   or (:status = 'ongoing' and a.startTime <= :now and a.endTime >= :now)
                   or (:status = 'finished' and a.endTime < :now)
                   or (:status = 'closed' and a.status = 'closed'))
            order by case when a.endTime < :now then 1 else 0 end asc, a.startTime asc
            """)
    Page<Activity> search(@Param("category") String category,
                          @Param("status") String status,
                          @Param("keyword") String keyword,
                          @Param("mineId") Long mineId,
                          @Param("now") LocalDateTime now,
                          Pageable pageable);
}
