package com.student.travel_planner.model;

import lombok.Getter;

@Getter
public enum Role {
    ROLE_ADMIN("Администратор"),
    ROLE_PLANNER("Планировщик"),
    ROLE_TRAVELER("Путешественник");

    private final String displayName;

    Role(String displayName) {
        this.displayName = displayName;
    }

    public static Role fromString(String text) {
        for (Role role : Role.values()) {
            if (role.name().equalsIgnoreCase(text) || role.displayName.equalsIgnoreCase(text)) {
                return role;
            }
        }
        throw new IllegalArgumentException("Неизвестная роль: " + text);
    }

    public String getRoleWithoutPrefix() {
        return this.name().replace("ROLE_", "");
    }
}