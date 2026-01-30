package com.app.evaljava.repository;

import com.app.evaljava.model.Exam;
import com.app.evaljava.model.Submission;
import com.app.evaljava.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SubmissionRepository extends JpaRepository<Submission, Long> {

    Optional<Submission> findByStudentAndExam(User student, Exam exam);

    List<Submission> findByExam(Exam exam);

    List<Submission> findByStudent(User student);

    long countByExamId(Long examId);


}
