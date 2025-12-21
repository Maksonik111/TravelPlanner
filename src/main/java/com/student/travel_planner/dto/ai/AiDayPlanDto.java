package com.student.travel_planner.dto.ai;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record AiDayPlanDto(
        int day,
        List<AiAttractionDto> morning,
        List<AiAttractionDto> afternoon,
        List<AiAttractionDto> evening,
        String notes
) {
}
