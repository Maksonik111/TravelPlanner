package com.student.travel_planner.model;

import lombok.Getter;

@Getter
public enum BookingStatus {
    PENDING("Ожидает подтверждения"),
    CONFIRMED("Подтверждено"),
    CANCELLED("Отменено"),
    COMPLETED("Завершено");

    private final String displayName;

    BookingStatus(String displayName) {
        this.displayName = displayName;
    }

    public static BookingStatus fromString(String text) {
        for (BookingStatus status : BookingStatus.values()) {
            if (status.name().equalsIgnoreCase(text) || status.displayName.equalsIgnoreCase(text)) {
                return status;
            }
        }
        throw new IllegalArgumentException("Неизвестный статус: " + text);
    }
}