package com.app.evaljava.service.impl;

import com.app.evaljava.dto.ClassroomDTO;
import com.app.evaljava.exception.ResourceNotFoundException;
import com.app.evaljava.model.Classroom;
import com.app.evaljava.model.Enrollment;
import com.app.evaljava.model.User;
import com.app.evaljava.repository.ClassroomRepository;
import com.app.evaljava.repository.EnrollmentRepository;
import com.app.evaljava.repository.ExamRepository;
import com.app.evaljava.service.interfaces.ClassroomService;
import jakarta.transaction.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class ClassroomServiceImpl implements ClassroomService {

    private final ClassroomRepository classroomRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final ExamRepository    examRepository;

    public ClassroomServiceImpl(ClassroomRepository classroomRepository,
                                EnrollmentRepository enrollmentRepository,
                                ExamRepository    examRepository) {

        this.classroomRepository = classroomRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.examRepository = examRepository;
    }

    @Override
    public Classroom createClassroom(ClassroomDTO dto, User teacher) {
        Classroom classroom = new Classroom();
        classroom.setName(dto.getName());
        classroom.setCode(UUID.randomUUID().toString().substring(0, 8));
        classroom.setTeacher(teacher);
        return classroomRepository.save(classroom);
    }

    @Override
    public List<Classroom> findByTeacher(User teacher) {
        return classroomRepository.findByTeacher(teacher);
    }

    @Override
    public List<User> getStudentsInClass(Long classroomId) {

        Classroom classroom = classroomRepository.findById(classroomId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Classroom", "id", classroomId)
                );


        return enrollmentRepository.findByClassroomId(classroomId).stream()
                .map(Enrollment::getStudent)
                .collect(Collectors.toList());
    }


    @Override
    public Classroom findById(Long classroomId) {
        return classroomRepository.findById(classroomId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Classroom", "id", classroomId)
                );
    }
    @Override
    public Classroom updateName(Long id, String name, Long teacherId) {
        Classroom c = classroomRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Aula no encontrada"));
        if (!c.getTeacher().getId().equals(teacherId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No eres dueñ@ de esta aula");
        }
        c.setName(name);
        return classroomRepository.save(c);
    }

    @Override
    @Transactional
    public void deleteClassroom(Long id, Long teacherId) {
        Classroom c = classroomRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Aula no encontrada"));

        if (!c.getTeacher().getId().equals(teacherId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No eres dueñ@ de esta aula");
        }

        long exams = examRepository.countByClassroomId(id);
        if (exams > 0) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No se puede eliminar: el aula tiene " + exams + " examen(es)"
            );
        }

        classroomRepository.delete(c);
    }
}
