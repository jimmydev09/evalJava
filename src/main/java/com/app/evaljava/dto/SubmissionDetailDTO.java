package com.app.evaljava.dto;

import lombok.Data;

import java.time.Instant;

@Data
public class SubmissionDetailDTO {
    private Long   id;
    private Long   examId;
    private String examTitle;
    private String studentUsername;
    private String respuesta;
    private String resultado;
    private Double nota;

    private String comentarioDocente;
    private Instant gradedAt;
    private Instant submittedAt;
}
