package com.app.evaljava.controller;

import com.app.evaljava.dto.ClassroomDTO;
import com.app.evaljava.dto.ClassroomUpdateDTO;
import com.app.evaljava.dto.UserResponseDTO;
import com.app.evaljava.model.Classroom;
import com.app.evaljava.model.User;
import com.app.evaljava.security.JwtUtils;
import com.app.evaljava.service.interfaces.ClassroomService;
import com.app.evaljava.service.interfaces.UserService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/classrooms")
public class ClassroomController {

    private final ClassroomService classroomService;
    private final UserService userService;
    private final JwtUtils jwtUtils;

    public ClassroomController(
            ClassroomService classroomService,
            UserService userService,
            JwtUtils jwtUtils
    ) {
        this.classroomService = classroomService;
        this.userService      = userService;
        this.jwtUtils         = jwtUtils;
    }

    // Crear aula (solo docentes)
    @PostMapping("/create")
    @PreAuthorize("hasRole('TEACHER')")
    public ResponseEntity<Classroom> crearClase(
            @RequestBody ClassroomDTO dto,
            @RequestHeader("Authorization") String authHeader
    ) {
        String token    = authHeader.replace("Bearer ", "");
        String username = jwtUtils.getUsernameFromToken(token);
        User teacher    = userService.findByUsername(username);

        Classroom created = classroomService.createClassroom(dto, teacher);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(created);
    }

    // Ver aulas creadas por el docente
    @GetMapping("/my-classes")
    @PreAuthorize("hasRole('TEACHER')")
    public ResponseEntity<List<Classroom>> misClases(
            @RequestHeader("Authorization") String authHeader
    ) {
        String token    = authHeader.replace("Bearer ", "");
        String username = jwtUtils.getUsernameFromToken(token);
        User teacher    = userService.findByUsername(username);

        List<Classroom> clases = classroomService.findByTeacher(teacher);
        return ResponseEntity.ok(clases);
    }

    // Listar estudiantes inscritos en una clase (solo docente)
    @GetMapping("/{classroomId}/students")
    @PreAuthorize("hasRole('TEACHER')")
    public ResponseEntity<List<UserResponseDTO>> listarEstudiantes(
            @PathVariable Long classroomId,
            @RequestHeader("Authorization") String authHeader
    ) {
        // Validar token (PreAuthorize ya lo hace, pero forzamos existencia)
        String token    = authHeader.replace("Bearer ", "");
        String username = jwtUtils.getUsernameFromToken(token);
        userService.findByUsername(username);

        // Obtener y mapear a DTO
        List<UserResponseDTO> dtos = classroomService
                .getStudentsInClass(classroomId)
                .stream()
                .map(u -> new UserResponseDTO(
                        u.getId(),
                        u.getUsername(),
                        u.getEmail(),
                        u.getRole()
                ))
                .collect(Collectors.toList());

        return ResponseEntity.ok(dtos);
    }

    // Detalle de un aula (docente o estudiante)
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('TEACHER','STUDENT')")
    public ResponseEntity<Classroom> getById(@PathVariable("id") Long id) {
        Classroom c = classroomService.findById(id);
        return ResponseEntity.ok(c);
    }
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('TEACHER')")
    public ResponseEntity<Classroom> update(
            @PathVariable Long id,
            @RequestBody ClassroomUpdateDTO dto,
            @RequestHeader("Authorization") String auth
    ){
        String username = jwtUtils.getUsernameFromToken(auth.replace("Bearer ",""));
        Long teacherId = userService.findByUsername(username).getId();
        Classroom c = classroomService.updateName(id, dto.getName(), teacherId);
        return ResponseEntity.ok(c);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('TEACHER')")
    public ResponseEntity<Void> delete(
            @PathVariable Long id,
            @RequestHeader("Authorization") String auth
    ){
        String username = jwtUtils.getUsernameFromToken(auth.replace("Bearer ",""));
        Long teacherId = userService.findByUsername(username).getId();
        classroomService.deleteClassroom(id, teacherId);
        return ResponseEntity.noContent().build();
    }
}
