package com.bluemoon.backend.repository;

import com.bluemoon.backend.entity.ActivityLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ActivityLogRepository extends JpaRepository<ActivityLog, Long> {

    List<ActivityLog> findTop100ByOrderByCreatedAtDesc();

    boolean existsByUsernameNot(String username);

    List<ActivityLog> findTop100ByTargetTypeOrderByCreatedAtDesc(String targetType);
}
