package com.campus.repository;

import com.campus.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByAccount(String account);

    boolean existsByAccount(String account);

    List<User> findByRole(String role);

    @Query("""
            select u from User u
            where :keyword = ''
               or u.name like concat('%', :keyword, '%')
               or u.account like concat('%', :keyword, '%')
            """)
    Page<User> search(@Param("keyword") String keyword, Pageable pageable);
}
