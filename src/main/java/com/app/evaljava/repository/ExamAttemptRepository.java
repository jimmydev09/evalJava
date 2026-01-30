// java
// src/main/java/com/app/evaljava/repository/ExamAttemptRepository.java
package com.app.evaljava.repository;

import com.app.evaljava.model.Exam;
import com.app.evaljava.model.ExamAttempt;
import com.app.evaljava.model.User;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ExamAttemptRepository extends JpaRepository<ExamAttempt, Long> {


    Optional<ExamAttempt> findByExamAndStudent(Exam exam, User student);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from ExamAttempt a where a.exam = :exam and a.student = :student")
    Optional<ExamAttempt> findByExamAndStudentForUpdate(@Param("exam") Exam exam, @Param("student") User student);

    void deleteByExamId(Long examId);
}