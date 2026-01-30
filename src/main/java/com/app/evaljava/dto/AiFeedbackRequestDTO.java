package com.app.evaljava.dto;
import lombok.Data;

@Data
public class AiFeedbackRequestDTO {
    private Long submissionId;
    private String model;

}