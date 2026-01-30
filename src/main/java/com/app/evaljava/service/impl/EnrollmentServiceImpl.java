package com.app.evaljava.service.impl;

import com.app.evaljava.model.Classroom;
import com.app.evaljava.model.Enrollment;
import com.app.evaljava.model.User;
import com.app.evaljava.repository.ClassroomRepository;
import com.app.evaljava.repository.EnrollmentRepository;
import com.app.evaljava.service.interfaces.EnrollmentService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class EnrollmentServiceImpl implements EnrollmentService {

    private final EnrollmentRepository enrollmentRepository;
    private final ClassroomRepository classroomRepository;

    public EnrollmentServiceImpl(EnrollmentRepository enrollmentRepository, ClassroomRepository classroomRepository) {
        this.enrollmentRepository = enrollmentRepository;
        this.classroomRepository = classroomRepository;
    }

    @Override
    public void enrollStudentToClass(String classroomCode, User student) {
        Classroom classroom = classroomRepository.findByCode(classroomCode)
                .orElseThrow(() -> new RuntimeException("Clase no encontrada con el código"));

        boolean yaInscrito = enrollmentRepository.findByStudentAndClassroom(student, classroom).isPresent();
        if (yaInscrito) {
            throw new RuntimeException("Ya estás inscrito en esta clase");
        }

        Enrollment enrollment = new Enrollment();
        enrollment.setClassroom(classroom);
        enrollment.setStudent(student);
        enrollmentRepository.save(enrollment);
    }

    @Override
    public List<Classroom> getClassroomsForStudent(User student) {
        return enrollmentRepository.findByStudent(student)
                .stream()
                .map(Enrollment::getClassroom)
                .toList();
    }
}
