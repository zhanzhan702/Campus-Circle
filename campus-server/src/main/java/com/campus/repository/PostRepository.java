package com.campus.repository;

import com.campus.entity.Post;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface PostRepository extends JpaRepository<Post, Long> {

    long countByStatus(String status);

    long countByUserId(Long userId);

    long countByUserIdAndStatus(Long userId, String status);

    Page<Post> findByUserIdOrderByCreateTimeDesc(Long userId, Pageable pageable);

    Page<Post> findByStatusOrderByCreateTimeDesc(String status, Pageable pageable);

    List<Post> findTop5ByStatusOrderByLikeCountDescCreateTimeDesc(String status);

    /** [{topic, count}] 话题聚合 */
    @Query("""
            select p.topic, count(p) from Post p
            where p.status = 'approved' and p.topic is not null and p.topic <> ''
            group by p.topic
            order by count(p) desc, p.topic asc
            """)
    List<Object[]> countApprovedByTopic();

    @Query("""
            select p from Post p
            where p.status = :status
              and (:topic = '' or p.topic = :topic)
              and (:keyword = '' or p.content like concat('%', :keyword, '%'))
              and (:type = '' or p.type = :type)
              and (:userId = 0 or p.userId = :userId)
            """)
    Page<Post> search(@Param("status") String status,
                      @Param("topic") String topic,
                      @Param("keyword") String keyword,
                      @Param("type") String type,
                      @Param("userId") Long userId,
                      Pageable pageable);
}
