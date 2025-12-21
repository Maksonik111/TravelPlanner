package com.student.travel_planner.dto.ai;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

import java.util.List;

public record TripPreferencesDto(
        @NotBlank String location,
        @Min(1) @Max(30) int days,
        List<String> interests,
        String travelPace, // медленно | нормально | быстро
        String budget, // маленький | средний | большой
        String withKids, // yes/no (строкой для простоты формы)
        String foodPreferences,
        String mobility, // на чём передвигаться
        String freeText
) {
}
