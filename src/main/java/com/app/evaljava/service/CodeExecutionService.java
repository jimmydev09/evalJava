package com.app.evaljava.service;

import com.app.evaljava.dto.ExecutionResultDTO;
import com.app.evaljava.runner.CodeRunner;
import org.springframework.stereotype.Service;

@Service
public class CodeExecutionService {

    private final CodeRunner runner;

    public CodeExecutionService(CodeRunner runner) {
        this.runner = runner;
    }

    public ExecutionResultDTO executeJavaCode(String code) {
        try {
            return runner.run(code);
        } catch (Exception e) {
            return new ExecutionResultDTO(null, "Runner error: " + e.getMessage(), "FAILURE", 0L);
        }
    }
}
