package com.app.evaljava.dto;

import lombok.Data;

@Data
public class SubmissionResponseDTO {
    private Long   id;
    private String studentUsername;
    private Long   examId;
    private String respuesta;
    private String resultado;
    private Double nota;
}
