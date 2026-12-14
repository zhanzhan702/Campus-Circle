package com.campus.repository;

import com.campus.entity.Message;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MessageRepository extends JpaRepository<Message, Long> {

    Page<Message> findByConversationIdOrderByCreateTimeAsc(Long conversationId, Pageable pageable);

    long countByConversationId(Long conversationId);

    @Query("select count(m) from Message m where m.toUserId = :uid and m.readFlag = false")
    long countUnread(@Param("uid") Long uid);

    @Modifying
    @Query("""
            update Message m set m.readFlag = true
            where m.conversationId = :conversationId and m.toUserId = :uid and m.readFlag = false
            """)
    int markConversationRead(@Param("conversationId") Long conversationId, @Param("uid") Long uid);
}
