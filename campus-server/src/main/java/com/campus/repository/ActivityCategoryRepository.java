package com.campus.repository;

import com.campus.entity.ActivityCategory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ActivityCategoryRepository extends JpaRepository<ActivityCategory, Long> {

    Optional<ActivityCategory> findByName(String name);

    List<ActivityCategory> findAllByOrderByIdAsc();
}
