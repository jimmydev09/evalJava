package com.app.evaljava.dto;

import lombok.Data;

import java.time.Instant;

@Data
public class SubmissionBriefDTO {
    private Long   id;
    private Long   examId;
    private String examTitle;
    private String studentUsername;
    private Double nota;
    private String status;
    private Instant submittedAt;

    private String comentarioDocente;
    private Instant gradedAt;

}
