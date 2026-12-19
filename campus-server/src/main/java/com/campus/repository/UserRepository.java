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

    /**
     * 首页搜索栏使用的公开用户搜索：只返回启用账号，支持姓名 / 学号工号 / 学院 / 班级；
     * 姓名完全匹配优先，其次是姓名前缀匹配，其余按 id 升序。
     */
    @Query("""
            select u from User u
            where u.status = 1
              and (u.name like concat('%', :keyword, '%')
                   or u.account like concat('%', :keyword, '%')
                   or u.college like concat('%', :keyword, '%')
                   or u.className like concat('%', :keyword, '%'))
            order by case when u.name = :keyword then 0
                          when u.name like concat(:keyword, '%') then 1
                          else 2 end, u.id asc
            """)
    Page<User> searchPublic(@Param("keyword") String keyword, Pageable pageable);
}
