package com.app.evaljava.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data @NoArgsConstructor @AllArgsConstructor
public class SubmissionViewDTO {
    private Long id;


    private Long examId;
    private String examTitle;


    private String respuesta;
    private String resultado;
    private Double nota;
    private String comentarioDocente;
    private Instant gradedAt;
    private Instant submittedAt;
}
