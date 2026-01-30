package com.app.evaljava.service.interfaces;

import com.app.evaljava.dto.AntiCheatResponse;
import com.app.evaljava.dto.ExamDTO;
import com.app.evaljava.dto.ExamUpdateDTO;
import com.app.evaljava.model.Exam;
import com.app.evaljava.model.ExamAttempt;
import com.app.evaljava.model.User;

import java.util.List;

public interface ExamService {
    Exam createExam(ExamDTO dto, User teacher);
    List<Exam> getExamsByTeacher(User teacher);
    List<Exam> getExamsForStudent(User student);


    Exam findById(Long examId);
    List<Exam> findByTeacher(User teacher);
    List<Exam> findExamsForStudent(User student);



    void studentLeftScreen(String examId, String studentId);
    void submitExam(String examId, String studentId);

    ExamAttempt getOrCreateAttempt(Exam exam, User student);
    void markAttemptSubmitted(Long examId, User student);

    void updateExam(Long id, ExamUpdateDTO dto, Long teacherId);
    void deleteExam(Long id, Long teacherId);

    AntiCheatResponse registerLeftScreen(Long examId, User student);


}
