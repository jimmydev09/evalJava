package com.app.evaljava.controller;

import com.app.evaljava.dto.AiFeedbackRequestDTO;
import com.app.evaljava.dto.AiFeedbackResponseDTO;

import com.app.evaljava.service.interfaces.AiFeedbackService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/ai")
@CrossOrigin(origins = "http://localhost:5173", methods = {RequestMethod.POST})
public class AiFeedbackController {

    private final AiFeedbackService aiFeedbackService;
    public AiFeedbackController(AiFeedbackService aiFeedbackService) {
        this.aiFeedbackService = aiFeedbackService;
    }

    @PostMapping("/feedback")
    @PreAuthorize("hasRole('TEACHER')")
    public ResponseEntity<AiFeedbackResponseDTO> feedback(@RequestBody AiFeedbackRequestDTO req) {
        AiFeedbackResponseDTO dto = aiFeedbackService.suggestForSubmission(
                req.getSubmissionId(),
                req.getModel()
        );
        return ResponseEntity.ok(dto);
    }
}
