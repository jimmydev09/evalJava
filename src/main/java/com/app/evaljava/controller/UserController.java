package com.app.evaljava.controller;

import com.app.evaljava.dto.UserDTO;
import com.app.evaljava.dto.UserResponseDTO;
import com.app.evaljava.model.Role;
import com.app.evaljava.model.User;
import com.app.evaljava.security.JwtUtils;
import com.app.evaljava.service.AuditLogService;
import com.app.evaljava.service.interfaces.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.app.evaljava.dto.LoginRequestDTO;
import com.app.evaljava.dto.LoginResponseDTO;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;
    private final AuditLogService auditLogService;
    private final JwtUtils jwtUtils;



    public UserController(UserService userService, JwtUtils jwtUtils, AuditLogService auditLogService) {
        this.userService = userService;
        this.jwtUtils = jwtUtils;
        this.auditLogService = auditLogService;
    }

    @PostMapping("/register")
    public ResponseEntity<UserResponseDTO> register(@RequestBody @Valid UserDTO userDTO) {
        UserResponseDTO response = userService.register(userDTO);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/hello")
    public String hello() {
        return "Hola desde el backend";
    }


    @PostMapping("/login")
    public ResponseEntity<LoginResponseDTO> login(@RequestBody LoginRequestDTO loginDTO,
                                                  HttpServletRequest request) {
        try {
            LoginResponseDTO response = userService.login(
                    loginDTO.getUsername(),
                    loginDTO.getPassword()
            );

            auditLogService.log(
                    loginDTO.getUsername(),
                    response.getRole().name(),
                    "LOGIN",
                    request.getRemoteAddr(),
                    "SUCCESS"
            );

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            auditLogService.log(
                    loginDTO.getUsername(),
                    "-",
                    "LOGIN",
                    request.getRemoteAddr(),
                    "FAILURE"
            );
            throw e;
        }
    }

    @GetMapping("/me")
    public ResponseEntity<UserResponseDTO> getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !authentication.isAuthenticated()) {
            return ResponseEntity.status(401).build();
        }

        UserDetails userDetails = (UserDetails) authentication.getPrincipal();
        String username = userDetails.getUsername();

        User user = userService.findByUsername(username);

        UserResponseDTO response = new UserResponseDTO();
        response.setId(user.getId());
        response.setUsername(user.getUsername());
        response.setEmail(user.getEmail());
        response.setRole(user.getRole());

        return ResponseEntity.ok(response);
    }




}
