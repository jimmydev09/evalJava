package com.app.evaljava.service.impl;

import com.app.evaljava.dto.SubmissionDTO;
import com.app.evaljava.model.Exam;
import com.app.evaljava.model.ExamAttempt;
import com.app.evaljava.model.Submission;
import com.app.evaljava.model.User;

import com.app.evaljava.repository.ExamRepository;
import com.app.evaljava.repository.SubmissionRepository;
import com.app.evaljava.service.interfaces.ExamService;
import com.app.evaljava.service.interfaces.SubmissionService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import com.app.evaljava.repository.EnrollmentRepository;


import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Service
public class SubmissionServiceImpl implements SubmissionService {

    private final SubmissionRepository submissionRepository;
    private final ExamRepository       examRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final ExamService         examService;



    public SubmissionServiceImpl(SubmissionRepository submissionRepository,
                                 ExamRepository       examRepository,
                                 EnrollmentRepository enrollmentRepository,
                                 ExamService         examService) {
        this.submissionRepository = submissionRepository;
        this.examRepository       = examRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.examService         = examService;


    }

    @Override
    public Submission submitExam(SubmissionDTO dto, User student) {
        Exam exam = examRepository.findById(dto.getExamId())
                .orElseThrow(() -> new RuntimeException("Examen no encontrado"));

        Long classroomId = exam.getClassroom().getId();
        if (!enrollmentRepository.existsByClassroomIdAndStudentId(classroomId, student.getId())) {
            throw new RuntimeException("No estás inscrito en el aula de este examen");
        }


        ExamAttempt att = examService.getOrCreateAttempt(exam, student);
        if (Boolean.TRUE.equals(att.getLocked())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Intento bloqueado por actividad sospechosa");
        }

        Instant now = Instant.now();
        if (exam.getStartAt() == null || exam.getEndAt() == null) {
            throw new RuntimeException("Examen sin ventana definida");
        }
        if (now.isBefore(exam.getStartAt())) throw new RuntimeException("El examen aún no ha iniciado");
        if (now.isAfter(exam.getEndAt()))   throw new RuntimeException("El examen ya finalizó");

        if (submissionRepository.findByStudentAndExam(student, exam).isPresent()) {
            throw new RuntimeException("Ya has enviado este examen");
        }

        Submission s = new Submission();
        s.setExam(exam);
        s.setStudent(student);
        s.setRespuesta(dto.getRespuesta());
        s.setResultado(dto.getResultado());
        s.setNota(null);
        s.setSubmittedAt(now);
        return submissionRepository.save(s);
    }


    @Override
    public List<Submission> getSubmissionsByStudent(User student) {
        return submissionRepository.findByStudent(student);
    }

    @Override
    public List<Submission> getGradedSubmissionsByStudent(User student) {
        return submissionRepository.findByStudent(student).stream()
                .filter(s -> s.getNota() != null)
                .toList();
    }

    @Override
    @Transactional
    public void calificar(Long submissionId, Double nota, Long teacherId, String comentarioDocente) {
        Submission submission = submissionRepository.findById(submissionId)
                .orElseThrow(() -> new RuntimeException("Entrega no encontrada"));

        if (!submission.getExam().getClassroom().getTeacher().getId().equals(teacherId)) {
            throw new RuntimeException("No tienes permiso para calificar esta entrega");
        }

        submission.setNota(nota);
        if (comentarioDocente != null) {
            submission.setComentarioDocente(comentarioDocente);
        }
        submission.setGradedAt(java.time.Instant.now());

        submissionRepository.save(submission);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Submission> getSubmissionsByExamId(Long examId, Long teacherId) {
        Exam exam = examRepository.findById(examId)
                .orElseThrow(() -> new RuntimeException("Examen no encontrado"));


        if (teacherId != null && !exam.getClassroom().getTeacher().getId().equals(teacherId)) {
            throw new RuntimeException("No tienes permiso para ver estas entregas");
        }

        return submissionRepository.findByExam(exam);
    }
    @Override
    @Transactional(readOnly = true)
    public Submission getSubmissionForTeacher(Long submissionId, Long teacherId) {
        Submission s = submissionRepository.findById(submissionId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Entrega no encontrada"));

        Long ownerId = s.getExam().getClassroom().getTeacher().getId();
        if (!ownerId.equals(teacherId)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "No tienes permiso para ver esta entrega");
        }
        return s;
    }

    @Override
    public Optional<Submission> findByStudentAndExam(User student, Exam exam) {
        return submissionRepository.findByStudentAndExam(student, exam);
    }

    @Override
    public int countByExam(Exam exam) {
        return submissionRepository.findByExam(exam).size();
    }


}
