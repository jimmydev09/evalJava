package com.app.evaljava.controller;

import com.app.evaljava.model.*;
import com.app.evaljava.repository.ExamAttemptRepository;
import com.app.evaljava.security.JwtUtils;
import com.app.evaljava.service.ProctorSessionService;
import com.app.evaljava.service.interfaces.ExamService;
import com.app.evaljava.service.interfaces.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/api/proctor")
@RequiredArgsConstructor
public class ProctoringController {

    private final ExamService examService;
    private final UserService userService;
    private final JwtUtils jwtUtils;
    private final ProctorSessionService proctor;

    private User me(String auth) {
        String username = jwtUtils.getUsernameFromToken(auth.replace("Bearer ",""));
        return userService.findByUsername(username);
    }

    private ExamAttempt getOrCreateAttempt(Long examId, User student) {
        Exam exam = examService.findById(examId);
        //garantiza intento existente
        return examService.getOrCreateAttempt(exam, student);
    }

    private static long asLong(Object v) {
        if (v == null) return 0L;
        if (v instanceof Number n) return n.longValue();
        try { return Long.parseLong(String.valueOf(v)); } catch (Exception e) { return 0L; }
    }
    private static int asInt(Object v) {
        if (v == null) return 0;
        if (v instanceof Number n) return n.intValue();
        try { return Integer.parseInt(String.valueOf(v)); } catch (Exception e) { return 0; }
    }

    @PostMapping("/exams/{examId}/session/start")
    @PreAuthorize("hasRole('STUDENT')")
    @Transactional
    public ResponseEntity<Void> start(@PathVariable Long examId,
                                      @RequestHeader("Authorization") String auth,
                                      @RequestBody(required = false) Map<String,Object> body,
                                      HttpServletRequest req) {
        User student = me(auth);
        ExamAttempt att = getOrCreateAttempt(examId, student);
        String fp = body == null ? null : (String) body.getOrDefault("deviceFp", null);
        String ua = req.getHeader("User-Agent");
        String ip = req.getRemoteAddr();
        proctor.start(att, fp, ua, ip);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/exams/{examId}/session/heartbeat")
    @PreAuthorize("hasRole('STUDENT')")
    @Transactional
    public ResponseEntity<Map<String,Object>> heartbeat(@PathVariable Long examId,
                                                        @RequestHeader("Authorization") String auth,
                                                        @RequestBody Map<String,Object> body) {

        User student = me(auth);
        ExamAttempt att = getOrCreateAttempt(examId, student);

        long gazeAway = asLong(body.get("gazeAwayMs"));
        long noFace   = asLong(body.get("noFaceMs"));
        int  facesMax = asInt(body.get("facesMax"));

        Map<String,Object> res = proctor.heartbeat(att, gazeAway, noFace, facesMax);
        return ResponseEntity.ok(res);
    }
    @PostMapping("/exams/{examId}/session/stop")
    @PreAuthorize("hasRole('STUDENT')")
    @Transactional
    public ResponseEntity<Void> stop(@PathVariable Long examId,
                                     @RequestHeader("Authorization") String auth) {
        User student = me(auth);
        ExamAttempt att = getOrCreateAttempt(examId, student);
        proctor.stop(att);
        return ResponseEntity.ok().build();
    }
}