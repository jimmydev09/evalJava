package com.app.evaljava.repository;

import com.app.evaljava.model.Classroom;
import com.app.evaljava.model.Enrollment;
import com.app.evaljava.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {

    Optional<Enrollment> findByStudentAndClassroom(User student, Classroom classroom);

    List<Enrollment> findByStudent(User student);

    List<Enrollment> findByClassroomId(Long classroomId);

    boolean existsByClassroomIdAndStudentId(Long classroomId, Long studentId);
}
