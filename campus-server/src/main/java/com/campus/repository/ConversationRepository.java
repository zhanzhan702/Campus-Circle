package com.campus.repository;

import com.campus.entity.Conversation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ConversationRepository extends JpaRepository<Conversation, Long> {

    Optional<Conversation> findByUserAAndUserB(Long userA, Long userB);

    @Query("select c from Conversation c where c.userA = :uid or c.userB = :uid order by c.lastTime desc")
    List<Conversation> findMine(@Param("uid") Long uid);
}
