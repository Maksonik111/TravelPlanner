package com.student.travel_planner.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@Data
public class YandexCaptchaResponse {

    @JsonProperty("status")
    private String status;

    @JsonProperty("message")
    private String message;

    public boolean isSuccess() {
        return "ok".equals(status);
    }
}
