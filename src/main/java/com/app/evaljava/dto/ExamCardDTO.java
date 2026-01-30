package com.app.evaljava.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.Instant;
import lombok.*;

@Data @AllArgsConstructor @NoArgsConstructor
public class ExamCardDTO {
    private Long id;
    private String title;
    private String description;
    private String classroomName;

    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Instant startAt;
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Instant endAt;


    private Boolean submitted;
    private Instant submittedAt;


    private Integer submissionsCount;
}
