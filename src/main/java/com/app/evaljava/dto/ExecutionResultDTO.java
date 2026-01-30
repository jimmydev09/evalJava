package com.app.evaljava.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ExecutionResultDTO {
    private String output;
    private String errors;
    private String status;
    private Long executionTimeMs;
}
