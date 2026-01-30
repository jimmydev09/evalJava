package com.app.evaljava.controller;

import com.app.evaljava.dto.*;
import com.app.evaljava.model.Submission;
import com.app.evaljava.model.User;
import com.app.evaljava.security.JwtUtils;
import com.app.evaljava.service.AuditLogService;
import com.app.evaljava.service.interfaces.SubmissionService;
import com.app.evaljava.service.interfaces.UserService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/submissions")
@CrossOrigin(origins = "http://localhost:5173")
public class SubmissionController {

    private final SubmissionService submissionService;
    private final UserService userService;
    private final JwtUtils jwtUtils;
    private final AuditLogService auditLogService;

    public SubmissionController(SubmissionService submissionService,
                                UserService userService,
                                JwtUtils jwtUtils,
                                AuditLogService auditLogService) {
        this.submissionService = submissionService;
        this.userService = userService;
        this.jwtUtils = jwtUtils;
        this.auditLogService = auditLogService;
    }

    // ENVIAR EXAMEN (ALUMNO)
    @PostMapping(
            value = "/submit",
            consumes = "application/json",
            produces = "application/json"
    )
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<SubmissionDetailDTO> enviarExamen(
            @RequestBody SubmissionDTO dto,
            @RequestHeader("Authorization") String authHeader,
            HttpServletRequest request) {

        String token = authHeader.replace("Bearer ", "");
        String username = jwtUtils.getUsernameFromToken(token);
        User student = userService.findByUsername(username);

        Submission submission = submissionService.submitExam(dto, student);

        auditLogService.log(
                student.getUsername(),
                student.getRole().name(),
                "SUBMIT_EXAM - examenId: " + dto.getExamId(),
                request.getRemoteAddr(),
                "SUCCESS"
        );

        return ResponseEntity.ok(toDetailDTO(submission));
    }

    // MIS CALIFICADAS (ALUMNO)
    @GetMapping("/my-graded")
    @PreAuthorize("hasRole('STUDENT')")
    @Transactional(readOnly = true)
    public ResponseEntity<List<SubmissionViewDTO>> verMisCalificaciones(
            @RequestHeader("Authorization") String authHeader) {

        String username = jwtUtils.getUsernameFromToken(authHeader.replace("Bearer ", ""));
        User student = userService.findByUsername(username);

        List<SubmissionViewDTO> dtos = submissionService.getGradedSubmissionsByStudent(student)
                .stream()
                .map(this::toViewDTO)
                .collect(Collectors.toList());

        return ResponseEntity.ok(dtos);
    }

    // MIS ENTREGAS (ALUMNO)
    @GetMapping("/my-submissions")
    @PreAuthorize("hasRole('STUDENT')")
    @Transactional(readOnly = true)
    public ResponseEntity<List<SubmissionViewDTO>> verMisEntregas(
            @RequestHeader("Authorization") String authHeader) {

        String username = jwtUtils.getUsernameFromToken(authHeader.replace("Bearer ", ""));
        User student = userService.findByUsername(username);

        List<SubmissionViewDTO> dtos = submissionService.getSubmissionsByStudent(student)
                .stream()
                .map(this::toViewDTO)
                .collect(Collectors.toList());

        return ResponseEntity.ok(dtos);
    }

    //  ENTREGAS DE UN EXAMEN (DOCENTE)
    @GetMapping("/exam/{examId}")
    @PreAuthorize("hasRole('TEACHER')")
    public ResponseEntity<List<SubmissionBriefDTO>> verEntregasDeExamen(
            @PathVariable Long examId,
            @RequestHeader("Authorization") String authHeader,
            HttpServletRequest request) {

        String token = authHeader.replace("Bearer ", "");
        String username = jwtUtils.getUsernameFromToken(token);
        User teacher = userService.findByUsername(username);

        List<Submission> entregas = submissionService.getSubmissionsByExamId(examId, teacher.getId());

        try {
            auditLogService.log(
                    teacher.getUsername(),
                    teacher.getRole().name(),
                    "VIEW_SUBMISSIONS - examId: " + examId,
                    request.getRemoteAddr(),
                    "SUCCESS"
            );
        } catch (Exception ignored) {}

        List<SubmissionBriefDTO> dtos = entregas.stream()
                .map(this::toBriefDTO)
                .toList();

        return ResponseEntity.ok(dtos);
    }

    // DETALLE DE UNA ENTREGA (DOCENTE)
    @GetMapping("/{submissionId}")
    @PreAuthorize("hasRole('TEACHER')")
    @Transactional(readOnly = true)
    public ResponseEntity<SubmissionDetailDTO> obtenerDetalle(
            @PathVariable Long submissionId,
            @RequestHeader("Authorization") String authHeader) {

        String token = authHeader.replace("Bearer ", "");
        String username = jwtUtils.getUsernameFromToken(token);
        User teacher = userService.findByUsername(username);

        Submission s = submissionService.getSubmissionForTeacher(submissionId, teacher.getId());
        return ResponseEntity.ok(toDetailDTO(s));
    }

    // CALIFICAR / EDITAR COMENTARIO (DOCENTE)
    @PostMapping("/grade")
    @PreAuthorize("hasRole('TEACHER')")
    public ResponseEntity<String> calificarEntrega(@RequestBody CalificacionDTO dto,
                                                   @RequestHeader("Authorization") String authHeader,
                                                   HttpServletRequest request) {

        String token = authHeader.replace("Bearer ", "");
        String username = jwtUtils.getUsernameFromToken(token);
        User teacher = userService.findByUsername(username);

        submissionService.calificar(
                dto.getSubmissionId(),
                dto.getNota(),
                teacher.getId(),
                dto.getComentarioDocente()
        );

        auditLogService.log(
                teacher.getUsername(),
                teacher.getRole().name(),
                "GRADE_SUBMISSION - submissionId: " + dto.getSubmissionId(),
                request.getRemoteAddr(),
                "SUCCESS"
        );

        return ResponseEntity.ok("Entrega calificada correctamente");
    }

    // MAPEADORES DTO
    private SubmissionBriefDTO toBriefDTO(Submission s) {
        SubmissionBriefDTO d = new SubmissionBriefDTO();
        d.setId(s.getId());
        d.setExamId(s.getExam().getId());
        d.setExamTitle(s.getExam().getTitle());
        d.setStudentUsername(s.getStudent().getUsername());
        d.setNota(s.getNota());
        d.setStatus(s.getNota() == null ? "ENVIADA" : "CALIFICADA");
        // extras
        d.setComentarioDocente(s.getComentarioDocente());
        d.setSubmittedAt(s.getSubmittedAt());
        d.setGradedAt(s.getGradedAt());
        return d;
    }

    private SubmissionDetailDTO toDetailDTO(Submission s) {
        SubmissionDetailDTO d = new SubmissionDetailDTO();
        d.setId(s.getId());
        d.setExamId(s.getExam().getId());
        d.setExamTitle(s.getExam().getTitle());
        d.setStudentUsername(s.getStudent().getUsername());
        d.setRespuesta(s.getRespuesta());
        d.setResultado(s.getResultado());
        d.setNota(s.getNota());
        // extras
        d.setComentarioDocente(s.getComentarioDocente());
        d.setSubmittedAt(s.getSubmittedAt());
        d.setGradedAt(s.getGradedAt());
        return d;
    }

    private SubmissionViewDTO toViewDTO(Submission s) {
        SubmissionViewDTO d = new SubmissionViewDTO();
        d.setId(s.getId());
        d.setExamId(s.getExam().getId());
        d.setExamTitle(s.getExam().getTitle());
        d.setRespuesta(s.getRespuesta());
        d.setResultado(s.getResultado());
        d.setNota(s.getNota());

        d.setComentarioDocente(s.getComentarioDocente());
        d.setSubmittedAt(s.getSubmittedAt());
        d.setGradedAt(s.getGradedAt());
        return d;
    }
}
