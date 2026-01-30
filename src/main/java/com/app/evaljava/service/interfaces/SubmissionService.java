package com.app.evaljava.service.interfaces;

import com.app.evaljava.dto.SubmissionDTO;
import com.app.evaljava.model.Exam;
import com.app.evaljava.model.Submission;
import com.app.evaljava.model.User;

import java.util.List;
import java.util.Optional;

public interface SubmissionService {
    Submission submitExam(SubmissionDTO dto, User student);
    List<Submission> getSubmissionsByStudent(User student);
    List<Submission> getGradedSubmissionsByStudent(User student);
    void calificar(Long submissionId, Double nota, Long teacherId,String comentarioDocente);
    List<Submission> getSubmissionsByExamId(Long examId, Long teacherId);
    Submission getSubmissionForTeacher(Long submissionId, Long teacherId);
    Optional<Submission> findByStudentAndExam(User student, Exam exam);
    int countByExam(Exam exam);
}
