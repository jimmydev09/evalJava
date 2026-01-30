package com.app.evaljava.dto;

import lombok.Data;

@Data
public class ExamStatusEvent {
    private String examId;
    private String studentId;
    private String status;
    private long timestamp;
    private String reason;


}