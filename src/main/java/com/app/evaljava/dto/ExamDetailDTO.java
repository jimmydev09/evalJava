// src/main/java/com/app/evaljava/dto/ExamDetailDTO.java
package com.app.evaljava.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.Instant;
import lombok.Data;

@Data
public class ExamDetailDTO {
    private Long id;
    private String title;
    private String description;
    private Long classroomId;


    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Instant startAt;

    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Instant endAt;
}
