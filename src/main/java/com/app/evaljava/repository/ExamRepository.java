package com.app.evaljava.repository;

import com.app.evaljava.model.Classroom;
import com.app.evaljava.model.Exam;
import com.app.evaljava.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface ExamRepository extends JpaRepository<Exam, Long> {
    List<Exam> findByClassroom(Classroom classroom);


    List<Exam> findByClassroom_Teacher(User teacher);


    List<Exam> findByClassroom_IdIn(Collection<Long> classroomIds);

    boolean existsByClassroomId(Long classroomId);
    long countByClassroomId(Long classroomId);
}
