
package com.app.evaljava.service.interfaces;

import com.app.evaljava.dto.AiFeedbackResponseDTO;

public interface AiFeedbackService {
    AiFeedbackResponseDTO suggestForSubmission(Long submissionId, String model);
}