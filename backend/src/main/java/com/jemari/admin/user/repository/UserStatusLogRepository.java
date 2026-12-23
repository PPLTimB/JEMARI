package com.jemari.admin.user.repository;

import com.jemari.admin.user.entity.UserStatusLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface UserStatusLogRepository extends JpaRepository<UserStatusLog, Long> {

    List<UserStatusLog> findByTargetUserIdOrderByCreatedAtDescIdDesc(Long targetUserId);
}
