package com.app.evaljava.controller;

import com.app.evaljava.dto.CodeExecutionDTO;
import com.app.evaljava.dto.ExecutionResultDTO;
import com.app.evaljava.model.User;
import com.app.evaljava.security.JwtUtils;
import com.app.evaljava.service.CodeExecutionService;
import com.app.evaljava.service.interfaces.UserService;
import com.app.evaljava.service.AuditLogService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/code")
public class CodeExecutionController {

    private final CodeExecutionService codeExecutionService;
    private final AuditLogService auditLogService;
    private final UserService userService;
    private final JwtUtils jwtUtils;

    public CodeExecutionController(CodeExecutionService codeExecutionService, AuditLogService auditLogService, UserService userService, JwtUtils jwtUtils) {
        this.codeExecutionService = codeExecutionService;
        this.auditLogService = auditLogService;
        this.userService = userService;
        this.jwtUtils = jwtUtils;
    }

    @PostMapping("/run")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<ExecutionResultDTO> runCode(@RequestBody CodeExecutionDTO codeDto,
                                                      @RequestHeader("Authorization") String authHeader,
                                                      HttpServletRequest request) {
        String token = authHeader.replace("Bearer ", "");
        String username = jwtUtils.getUsernameFromToken(token);
        User student = userService.findByUsername(username);

        ExecutionResultDTO result = codeExecutionService.executeJavaCode(codeDto.getCode());

        auditLogService.log(
                student.getUsername(),
                student.getRole().name(),
                "EXECUTE_CODE - examenId: " + codeDto.getExamId(),
                request.getRemoteAddr(),
                result.getStatus(),
                codeDto.getCode(),
                buildResultDetails(result)
        );

        return ResponseEntity.ok(result);
    }
    private String buildResultDetails(ExecutionResultDTO result) {
        StringBuilder builder = new StringBuilder();
        builder.append("output: ")
                .append(result.getOutput() == null ? "" : result.getOutput())
                .append("\nerrors: ")
                .append(result.getErrors() == null ? "" : result.getErrors());

        if (result.getExecutionTimeMs() != null) {
            builder.append("\nexecutionTimeMs: ").append(result.getExecutionTimeMs());
        }
        return builder.toString();
    }
}
