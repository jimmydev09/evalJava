package com.app.evaljava.dto;
import lombok.Data;
import java.time.Instant;

@Data
public class ExamUpdateDTO {
    private String title;
    private String description;
    private Instant startAt;
    private Instant endAt;
}