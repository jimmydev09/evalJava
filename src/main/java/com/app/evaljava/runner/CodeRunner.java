package com.app.evaljava.runner;

import com.app.evaljava.dto.ExecutionResultDTO;

public interface CodeRunner {
    ExecutionResultDTO run(String code) throws Exception;

}