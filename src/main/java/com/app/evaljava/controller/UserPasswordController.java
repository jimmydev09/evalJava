package com.app.evaljava.controller;

import com.app.evaljava.model.User;
import com.app.evaljava.security.JwtUtils;
import com.app.evaljava.service.interfaces.UserService;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users/password")
@CrossOrigin(origins = "http://localhost:5173")
public class UserPasswordController {

    private final UserService userService;
    private final JwtUtils jwtUtils;

    public UserPasswordController(UserService userService, JwtUtils jwtUtils) {
        this.userService = userService;
        this.jwtUtils = jwtUtils;
    }

    @PostMapping("/forgot")
    public ResponseEntity<String> forgot(@RequestBody ForgotReq req) {
        userService.requestPasswordReset(req.getEmailOrUsername());
        return ResponseEntity.ok("Si el usuario existe, se envió un correo con instrucciones.");
    }

    @PostMapping("/reset")
    public ResponseEntity<String> reset(@RequestBody ResetReq req) {
        userService.resetPassword(req.getToken(), req.getNewPassword());
        return ResponseEntity.ok("Contraseña restablecida correctamente.");
    }

    @PostMapping("/change")
    @PreAuthorize("hasAnyRole('STUDENT','TEACHER')")
    public ResponseEntity<String> change(@RequestHeader("Authorization") String authHeader,
                                         @RequestBody ChangeReq req) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return ResponseEntity.status(401).body("Header Authorization inválido");
        }

        String token = authHeader.replace("Bearer ", "");
        String username = jwtUtils.getUsernameFromToken(token);
        User user = userService.findByUsername(username);
        userService.changePassword(user.getId(), req.getOldPassword(), req.getNewPassword());
        return ResponseEntity.ok("Contraseña actualizada.");
    }

    @Data
    static class ForgotReq {
        private String emailOrUsername;
    }
    @Data
    static class ResetReq  {
        private String token; private String newPassword;
    }

    @Data
    @NoArgsConstructor
    static class ChangeReq {
        @ToString.Exclude
        private String oldPassword;
        @ToString.Exclude
        private String newPassword;
    }
}