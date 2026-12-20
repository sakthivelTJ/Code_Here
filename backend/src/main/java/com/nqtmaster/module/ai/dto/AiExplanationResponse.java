package com.nqtmaster.module.ai.dto;

public record AiExplanationResponse(
        Long questionId,
        String explanationText,
        String solutionSteps,
        String shortTrick,
        String alternativeApproach,
        String providerName,
        boolean cached
) {
}
