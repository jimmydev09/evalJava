package com.app.evaljava.controller;

import com.app.evaljava.dto.EnrollmentRequestDTO;
import com.app.evaljava.model.Classroom;
import com.app.evaljava.model.User;
import com.app.evaljava.security.JwtUtils;
import com.app.evaljava.service.interfaces.EnrollmentService;
import com.app.evaljava.service.interfaces.UserService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/enrollments")
public class EnrollmentController {

    private final EnrollmentService enrollmentService;
    private final UserService userService;
    private final JwtUtils jwtUtils;

    public EnrollmentController(EnrollmentService enrollmentService,
                                UserService userService,
                                JwtUtils jwtUtils) {
        this.enrollmentService = enrollmentService;
        this.userService = userService;
        this.jwtUtils = jwtUtils;
    }

    @PostMapping("/join")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<String> unirseAClase(@RequestBody EnrollmentRequestDTO dto,
                                               @RequestHeader("Authorization") String authHeader) {
        String token = authHeader.replace("Bearer ", "");
        String username = jwtUtils.getUsernameFromToken(token);
        User student = userService.findByUsername(username);

        enrollmentService.enrollStudentToClass(dto.getClassroomCode(), student);
        return ResponseEntity.ok("Inscripción exitosa a la clase");
    }

    @GetMapping("/my-classes")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<List<Classroom>> verMisClases(@RequestHeader("Authorization") String authHeader) {
        String token = authHeader.replace("Bearer ", "");
        String username = jwtUtils.getUsernameFromToken(token);
        User student = userService.findByUsername(username);

        List<Classroom> clases = enrollmentService.getClassroomsForStudent(student);
        return ResponseEntity.ok(clases);
    }
}
