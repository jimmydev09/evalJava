package com.app.evaljava.controller;

import com.app.evaljava.dto.AntiCheatResponse;
import com.app.evaljava.dto.ExamCardDTO;
import com.app.evaljava.dto.ExamDTO;
import com.app.evaljava.dto.ExamUpdateDTO;
import com.app.evaljava.model.Exam;
import com.app.evaljava.model.ExamAttempt;
import com.app.evaljava.model.Submission;
import com.app.evaljava.model.User;
import com.app.evaljava.security.ExamSessionLimiter;
import com.app.evaljava.security.JwtUtils;
import com.app.evaljava.service.AuditLogService;
import com.app.evaljava.service.interfaces.ExamService;
import com.app.evaljava.service.interfaces.SubmissionService;
import com.app.evaljava.service.interfaces.UserService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/exams")
public class ExamController {

    private final ExamService examService;
    private final UserService userService;
    private final JwtUtils jwtUtils;
    private final AuditLogService auditLogService;
    private final ExamSessionLimiter examSessionLimiter;

    private final SubmissionService submissionService;

    public ExamController(ExamService examService,
                          UserService userService,
                          JwtUtils jwtUtils,
                          SubmissionService submissionService,
                          AuditLogService auditLogService,
                          ExamSessionLimiter examSessionLimiter
    ) {
        this.examService = examService;
        this.userService = userService;
        this.jwtUtils = jwtUtils;
        this.submissionService = submissionService;
        this.auditLogService = auditLogService;
        this.examSessionLimiter = examSessionLimiter;
    }

    @PostMapping("/{examId}/start")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<Map<String,Object>> startExam(
            @PathVariable Long examId,
            @RequestHeader("Authorization") String authHeader,
            @RequestHeader(value = "X-Client-Session", required = false) String clientSid,
            HttpServletRequest request) {

        String token = authHeader.replace("Bearer ", "");
        String username = jwtUtils.getUsernameFromToken(token);
        User student = userService.findByUsername(username);

        Exam exam = examService.findById(examId);
        ExamAttempt attempt = examService.getOrCreateAttempt(exam, student);

        boolean ok = examSessionLimiter.acquire(examId, student.getId(), clientSid);
        if (!ok) {
            Map<String,Object> body = new HashMap<>();
            body.put("started", false);
            body.put("exclusiveBlocked", true);
            body.put("message", "El examen ya está siendo rendido desde otro dispositivo con esta cuenta.");
            return ResponseEntity.status(423).body(body);
        }

        Map<String,Object> body = new HashMap<>();
        body.put("started", true);
        body.put("examId", examId);
        body.put("attemptId", attempt.getId());
        return ResponseEntity.ok(body);
    }

    @PostMapping("/create")
    @PreAuthorize("hasRole('TEACHER')")
    public ResponseEntity<Exam> crearExamen(@RequestBody ExamDTO dto,
                                            @RequestHeader("Authorization") String authHeader) {
        String username = jwtUtils.getUsernameFromToken(authHeader.replace("Bearer ", ""));
        User teacher = userService.findByUsername(username);
        Exam exam = examService.createExam(dto, teacher);
        return ResponseEntity.ok(exam);
    }

    @GetMapping("/{examId}")
    @PreAuthorize("hasAnyRole('TEACHER','STUDENT')")
    public ResponseEntity<ExamDTO> getExam(@PathVariable Long examId) {
        Exam e = examService.findById(examId);
        ExamDTO dto = new ExamDTO();
        dto.setTitle(e.getTitle());
        dto.setDescription(e.getDescription());
        dto.setClassroomId(e.getClassroom().getId());
        dto.setStartAt(e.getStartAt());
        dto.setEndAt(e.getEndAt());
        return ResponseEntity.ok(dto);
    }

    @GetMapping("/teacher/my-exams")
    @PreAuthorize("hasRole('TEACHER')")
    public ResponseEntity<List<Exam>> listarExamenesDocente(
            @RequestHeader("Authorization") String authHeader) {
        String username = jwtUtils.getUsernameFromToken(authHeader.replace("Bearer ", ""));
        User teacher = userService.findByUsername(username);
        return ResponseEntity.ok(examService.getExamsByTeacher(teacher));
    }

    @GetMapping("/student/my-exams")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<List<Exam>> verExamenesAsignados(
            @RequestHeader("Authorization") String authHeader) {
        String username = jwtUtils.getUsernameFromToken(authHeader.replace("Bearer ", ""));
        User student = userService.findByUsername(username);
        return ResponseEntity.ok(examService.getExamsForStudent(student));
    }



    @PostMapping("/{examId}/left-screen")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<AntiCheatResponse> leftScreen(
            @PathVariable Long examId,
            @RequestHeader("Authorization") String authHeader,
            @RequestHeader(value = "X-Client-Session", required = false) String clientSid,
            HttpServletRequest request) {

        String token = authHeader.replace("Bearer ", "");
        String username = jwtUtils.getUsernameFromToken(token);
        User student = userService.findByUsername(username);

        AntiCheatResponse resp = examService.registerLeftScreen(examId, student);
        if (resp.isLocked()) {
                   // libera la sesión exclusiva si el intento quedó bloqueado
                           examSessionLimiter.release(examId, student.getId(), clientSid);
                }


        auditLogService.log(
                student.getUsername(),
                student.getRole().name(),
                "EXAM_LEFT_SCREEN - examId:" + examId + " count:" + resp.getFocusLostCount(),
                request.getRemoteAddr(),
                resp.isLocked() ? "LOCKED" : "WARN"
        );

        return ResponseEntity.ok(resp);
    }

    @PostMapping("/{examId}/submit")
    public ResponseEntity<Void> submitExam(
            @PathVariable String examId,
            @RequestParam String studentId) {
        examService.submitExam(examId, studentId);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/{examId}/me")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<Map<String,Object>> myExamStatus(
            @PathVariable Long examId,
            @RequestHeader("Authorization") String authHeader,
            @RequestHeader(value = "X-Client-Session", required = false) String clientSid) {

        String username = jwtUtils.getUsernameFromToken(authHeader.replace("Bearer ", ""));
        User student = userService.findByUsername(username);

        Exam exam = examService.findById(examId);
        ExamAttempt attempt = examService.getOrCreateAttempt(exam, student);

        Instant now = Instant.now();
        String windowStatus;
        Long remaining = 0L;
        Long opensIn = null;

        if (Boolean.TRUE.equals(attempt.getLocked())) {
            windowStatus = "LOCKED";
        } else if (now.isBefore(exam.getStartAt())) {
            windowStatus = "NOT_STARTED";
            opensIn = Duration.between(now, exam.getStartAt()).getSeconds();
        } else if (now.isAfter(exam.getEndAt())) {
            windowStatus = "CLOSED";
        } else {
            windowStatus = "OPEN";
            remaining = Duration.between(now, exam.getEndAt()).getSeconds();
            if (remaining < 0) remaining = 0L;
        }

        if ("OPEN".equals(windowStatus) && attempt.getSubmittedAt() == null) {
            boolean ok = examSessionLimiter.acquire(examId, student.getId(), clientSid);
            if (!ok) {
                //423 LOCKED
                Map<String,Object> body = new HashMap<>();
                body.put("windowStatus", windowStatus);
                body.put("exclusiveBlocked", true);
                body.put("message", "El examen ya está siendo rendido desde otro dispositivo con esta cuenta.");
                return ResponseEntity.status(423).body(body);
            }
        }


        Map<String,Object> body = new HashMap<>();
        body.put("windowStatus", windowStatus);
        body.put("remainingSeconds", remaining);
        body.put("opensInSeconds", opensIn);

        body.put("submitted", attempt.getSubmittedAt() != null);
        body.put("submittedAt", attempt.getSubmittedAt());

        body.put("locked", attempt.getLocked() != null && attempt.getLocked());
        body.put("lockReason", attempt.getLockReason());
        body.put("lockedAt", attempt.getLockedAt());

        return ResponseEntity.ok(body);
    }



    // Submission
    @PostMapping("/{examId}/mark-submitted")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<Void> markSubmitted(
            @PathVariable Long examId,
            @RequestHeader("Authorization") String authHeader,
           @RequestHeader(value = "X-Client-Session", required = false) String clientSid) {

        String username = jwtUtils.getUsernameFromToken(authHeader.replace("Bearer ", ""));
        User student = userService.findByUsername(username);
        examService.markAttemptSubmitted(examId, student);
        examSessionLimiter.release(examId, student.getId(), clientSid);
        return ResponseEntity.ok().build();
    }
    @GetMapping("/student")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<List<ExamCardDTO>> listForStudent(
            @RequestHeader("Authorization") String auth) {

        String username = jwtUtils.getUsernameFromToken(auth.replace("Bearer ",""));
        User student = userService.findByUsername(username);

        List<Exam> exams = examService.findExamsForStudent(student);

        List<ExamCardDTO> out = exams.stream().map(e -> {
            Optional<Submission> subOpt = submissionService.findByStudentAndExam(student, e);
            boolean submitted = subOpt.isPresent();
            Instant submittedAt = subOpt.map(Submission::getSubmittedAt).orElse(null);
            return new ExamCardDTO(
                    e.getId(),
                    e.getTitle(),
                    e.getDescription(),
                    e.getClassroom().getName(),
                    e.getStartAt(),
                    e.getEndAt(),
                    submitted,
                    submittedAt,
                    null // submissionsCount (solo docente)
            );
        }).toList();

        return ResponseEntity.ok(out);
    }

    @GetMapping("/teacher")
    @PreAuthorize("hasRole('TEACHER')")
    public ResponseEntity<List<ExamCardDTO>> listForTeacher(
            @RequestHeader("Authorization") String auth) {

        String username = jwtUtils.getUsernameFromToken(auth.replace("Bearer ",""));
        User teacher = userService.findByUsername(username);

        List<Exam> exams = examService.findByTeacher(teacher);

        List<ExamCardDTO> out = exams.stream().map(e ->
                new ExamCardDTO(
                        e.getId(),
                        e.getTitle(),
                        e.getDescription(),
                        e.getClassroom().getName(),
                        e.getStartAt(),
                        e.getEndAt(),
                        null, // submitted
                        null, // submittedAt
                        submissionService.countByExam(e)
                )
        ).toList();

        return ResponseEntity.ok(out);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('TEACHER')")
    public ResponseEntity<Void> actualizar(
            @PathVariable Long id,
            @RequestBody ExamUpdateDTO dto,
            @RequestHeader("Authorization") String authHeader) {

        String token = authHeader.replace("Bearer ", "");
        String username = jwtUtils.getUsernameFromToken(token);
        User teacher = userService.findByUsername(username);

        examService.updateExam(id, dto, teacher.getId());
        return ResponseEntity.noContent().build(); // 👈 204 No Content (evita serializar LAZY)
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('TEACHER')")
    public ResponseEntity<Void> delete(
            @PathVariable Long id,
            @RequestHeader("Authorization") String auth
    ){
        String username = jwtUtils.getUsernameFromToken(auth.replace("Bearer ",""));
        Long teacherId = userService.findByUsername(username).getId();
        examService.deleteExam(id, teacherId);
        return ResponseEntity.noContent().build();
    }




}