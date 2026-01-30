package com.app.evaljava.service.impl;

import com.app.evaljava.dto.AntiCheatResponse;
import com.app.evaljava.dto.ExamDTO;
import com.app.evaljava.dto.ExamStatusEvent;
import com.app.evaljava.dto.ExamUpdateDTO;
import com.app.evaljava.exception.ResourceNotFoundException;
import com.app.evaljava.model.*;
import com.app.evaljava.repository.*;
import com.app.evaljava.service.interfaces.ExamService;
import com.app.evaljava.controller.ExamWebSocketController;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Service
public class ExamServiceImpl implements ExamService {

    private final ExamRepository examRepository;
    private final ClassroomRepository classroomRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final ExamAttemptRepository attemptRepository;
    private final ExamWebSocketController wsController;
    private final SubmissionRepository submissionRepository;
    private final ConcurrentHashMap<String, Object> attemptLocks = new ConcurrentHashMap<>();

    public ExamServiceImpl(ExamRepository examRepository,
                           ClassroomRepository classroomRepository,
                           EnrollmentRepository enrollmentRepository,
                           ExamAttemptRepository attemptRepository,
                           ExamWebSocketController wsController,
                           SubmissionRepository submissionRepository) {
        this.examRepository = examRepository;
        this.classroomRepository = classroomRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.attemptRepository = attemptRepository;
        this.wsController = wsController;
        this.submissionRepository = submissionRepository;
    }

    @Override
    public Exam createExam(ExamDTO dto, User teacher) {
        Classroom classroom = classroomRepository.findById(dto.getClassroomId())
                .orElseThrow(() -> new RuntimeException("Aula no encontrada"));
        if (!classroom.getTeacher().getId().equals(teacher.getId())) {
            throw new RuntimeException("No tienes permiso");
        }

        Exam exam = new Exam();
        exam.setTitle(dto.getTitle());
        exam.setDescription(dto.getDescription());
        exam.setClassroom(classroom);
        exam.setTimeLimit(dto.getTimeLimit());
        exam.setStartAt(dto.getStartAt());
        exam.setEndAt(dto.getEndAt());
        return examRepository.save(exam);
    }

    @Override
    public Exam findById(Long examId) {
        return examRepository.findById(examId)
                .orElseThrow(() -> new ResourceNotFoundException("Exam", "id", examId));
    }

    @Override
    public List<Exam> findByTeacher(User teacher) {
        return examRepository.findByClassroom_Teacher(teacher);
    }

    @Override
    public List<Exam> findExamsForStudent(User student) {
        List<Long> classIds = enrollmentRepository.findByStudent(student)
                .stream()
                .map(en -> en.getClassroom().getId())
                .toList();
        if (classIds.isEmpty()) return List.of();
        return examRepository.findByClassroom_IdIn(classIds);
    }

    @Override
    public List<Exam> getExamsByTeacher(User teacher) {
        return classroomRepository.findByTeacher(teacher).stream()
                .flatMap(c -> examRepository.findByClassroom(c).stream())
                .collect(Collectors.toList());
    }

    @Override
    public List<Exam> getExamsForStudent(User student) {
        return enrollmentRepository.findByStudent(student).stream()
                .map(Enrollment::getClassroom)
                .flatMap(c -> examRepository.findByClassroom(c).stream())
                .collect(Collectors.toList());
    }

    @Override
    public void studentLeftScreen(String examId, String studentId) {
        ExamStatusEvent evt = new ExamStatusEvent();
        evt.setExamId(examId);
        evt.setStudentId(studentId);
        evt.setStatus("LEFT_SCREEN");
        evt.setTimestamp(System.currentTimeMillis());
        wsController.sendExamStatus(evt);
    }

    @Override
    public void submitExam(String examId, String studentId) {
        ExamStatusEvent evt = new ExamStatusEvent();
        evt.setExamId(examId);
        evt.setStudentId(studentId);
        evt.setStatus("SUBMITTED");
        evt.setTimestamp(System.currentTimeMillis());
        wsController.sendExamStatus(evt);
    }

    @Override
    public void markAttemptSubmitted(Long examId, User student) {
        Exam exam = findById(examId);

        ExamAttempt att = attemptRepository
                .findByExamAndStudent(exam, student)
                .orElseThrow(() -> new RuntimeException("No existe un intento activo para este examen"));

        if (att.getSubmittedAt() == null) {
            att.setSubmittedAt(Instant.now());
            attemptRepository.save(att);
        }
    }

    @Override
    @Transactional
    public void updateExam(Long id, ExamUpdateDTO dto, Long teacherId) {
        Exam e = examRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Examen no encontrado"));

        if (!e.getClassroom().getTeacher().getId().equals(teacherId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No eres dueñ@ de este examen");
        }

        if (dto.getTitle() != null)       e.setTitle(dto.getTitle());
        if (dto.getDescription() != null) e.setDescription(dto.getDescription());
        if (dto.getStartAt() != null)     e.setStartAt(dto.getStartAt());
        if (dto.getEndAt() != null)       e.setEndAt(dto.getEndAt());

        if (e.getStartAt() != null && e.getEndAt() != null && e.getEndAt().isBefore(e.getStartAt())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La fecha de fin no puede ser anterior al inicio");
        }

        examRepository.save(e);
    }

    @Override
    @Transactional
    public void deleteExam(Long id, Long teacherId) {
        Exam e = examRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Examen no encontrado"));

        if (!e.getClassroom().getTeacher().getId().equals(teacherId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No eres dueñ@ de este examen");
        }

        long subs = submissionRepository.countByExamId(id);
        if (subs > 0) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No se puede eliminar: el examen tiene " + subs + " entrega(s)"
            );
        }

        if (attemptRepository != null) {
            attemptRepository.deleteByExamId(id);
        }

        examRepository.delete(e);
    }

    @Override
    @Transactional
    public ExamAttempt getOrCreateAttempt(Exam exam, User student) {
        return attemptRepository.findByExamAndStudentForUpdate(exam, student)
                .orElseGet(() -> {
                    ExamAttempt att = new ExamAttempt();
                    att.setExam(exam);
                    att.setStudent(student);
                    att.setStartedAt(Instant.now());
                    att.setFocusLostCount(0);
                    att.setLocked(false);
                    try {
                        return attemptRepository.saveAndFlush(att);
                    } catch (DataIntegrityViolationException dup) {
                        // otro hilo lo creó: leo el existente bajo lock y relanzo si no existe
                        return attemptRepository.findByExamAndStudentForUpdate(exam, student)
                                .orElseThrow(() -> new RuntimeException(dup));
                    }
                });
    }

    @Override
    @Transactional
    public AntiCheatResponse registerLeftScreen(Long examId, User student) {
        Exam exam = findById(examId);
        ExamAttempt att = getOrCreateAttempt(exam, student);

        if (Boolean.TRUE.equals(att.getLocked())) {
            AntiCheatResponse r = new AntiCheatResponse();
            r.setFocusLostCount(att.getFocusLostCount() == null ? 0 : att.getFocusLostCount());
            r.setLocked(true);
            r.setLockReason(att.getLockReason());
            r.setLockedAt(att.getLockedAt());
            return r;
        }

        int count = (att.getFocusLostCount() == null ? 0 : att.getFocusLostCount()) + 1;
        att.setFocusLostCount(count);

        boolean nowLocked = false;
        if (count >= 1) {
            att.setLocked(true);
            att.setLockedAt(Instant.now());
            att.setLockReason("Cambio de pestaña/ventana durante el examen");
            nowLocked = true;
        }

        attemptRepository.save(att);

        ExamStatusEvent evt = new ExamStatusEvent();
        evt.setExamId(String.valueOf(examId));
        evt.setStudentId(String.valueOf(student.getId()));
        evt.setTimestamp(System.currentTimeMillis());
        if (nowLocked) {
            evt.setStatus("LOCKED");
            evt.setReason(att.getLockReason());
        } else {
            evt.setStatus("LEFT_SCREEN");
            evt.setReason("LEFT_SCREEN");
        }

        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                wsController.sendExamStatus(evt);
            }
        });

        AntiCheatResponse r = new AntiCheatResponse();
        r.setFocusLostCount(count);
        r.setLocked(Boolean.TRUE.equals(att.getLocked()));
        r.setLockReason(att.getLockReason());
        r.setLockedAt(att.getLockedAt());
        return r;
    }
}