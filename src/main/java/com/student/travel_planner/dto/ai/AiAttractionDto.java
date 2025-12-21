package com.student.travel_planner.dto.ai;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record AiAttractionDto(
        String name,
        String category,
        String description,
        Double lat,
        Double lon,
        String estimatedTime,
        String priceRange
) {
}
