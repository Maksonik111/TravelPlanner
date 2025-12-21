package com.student.travel_planner.dto.ai;

import java.util.Optional;

public record AiPlanParseResult(
        AiPlanDto plan,
        String rawJson,
        String error
) {
    public boolean isOk() {
        return error == null || error.isBlank();
    }

    public Optional<AiPlanDto> planOpt() {
        return Optional.ofNullable(plan);
    }
}
