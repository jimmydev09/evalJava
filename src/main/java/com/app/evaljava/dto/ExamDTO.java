package com.app.evaljava.dto;

import lombok.Data;


import java.time.Instant;

@Data
public class ExamDTO {
    private String title;
    private String description;
    private Integer timeLimit;
    private Long classroomId;

    private Instant startAt;
    private Instant endAt;

}
