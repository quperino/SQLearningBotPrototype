package ru.quperino.services;

import ru.quperino.dto.SolutionCheckRequest;
import ru.quperino.dto.SolutionCheckResponse;

public interface AIEvaluationService {
    SolutionCheckResponse evaluate(SolutionCheckRequest request);
}
