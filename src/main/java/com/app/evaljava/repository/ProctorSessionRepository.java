package com.app.evaljava.repository;

import com.app.evaljava.model.ProctorSession;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface ProctorSessionRepository extends JpaRepository<ProctorSession, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from ProctorSession s where s.attempt.id = :attemptId and s.status = 'ACTIVE'")
    List<ProctorSession> findActiveForUpdate(@Param("attemptId") Long attemptId);
}