package com.student.travel_planner.dto.ai;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record AiPlanDto(
        String title,
        String description,
        List<AiDayPlanDto> dailyPlans,
        String estimatedBudget,
        List<String> tips
) {
}
