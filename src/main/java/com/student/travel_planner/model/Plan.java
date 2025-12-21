package com.student.travel_planner.model;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "plans")
public class Plan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "route_id", nullable = false)
    private Route route;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false)
    private LocalDate dateStart;

    @Column(nullable = false)
    private LocalDate dateEnd;

    @Column(columnDefinition = "TEXT")
    private String details;

    // Конструкторы
    public Plan() {
    }

    public Plan(Route route, User user, LocalDate dateStart, LocalDate dateEnd, String details) {
        this.route = route;
        this.user = user;
        this.dateStart = dateStart;
        this.dateEnd = dateEnd;
        this.details = details;
    }

    // Геттеры
    public Long getId() {
        return id;
    }

    public Route getRoute() {
        return route;
    }

    public User getUser() {
        return user;
    }

    public LocalDate getDateStart() {
        return dateStart;
    }

    public LocalDate getDateEnd() {
        return dateEnd;
    }

    public String getDetails() {
        return details;
    }


    // Сеттеры
    public void setId(Long id) {
        this.id = id;
    }

    public void setRoute(Route route) {
        this.route = route;
        if (route != null && !route.getPlans().contains(this)) {
            route.getPlans().add(this);
        }
    }

    public void setUser(User user) {
        this.user = user;
        if (user != null && !user.getPlans().contains(this)) {
            user.getPlans().add(this);
        }
    }

    public void setDateStart(LocalDate dateStart) {
        this.dateStart = dateStart;
    }

    public void setDateEnd(LocalDate dateEnd) {
        this.dateEnd = dateEnd;
    }

    public void setDetails(String details) {
        this.details = details;
    }



    // Проверка активен ли план
    public boolean isActive() {
        LocalDate today = LocalDate.now();
        return !dateStart.isAfter(today) && !dateEnd.isBefore(today);
    }

    // Длительность в днях
    public int getDurationInDays() {
        return (int) java.time.temporal.ChronoUnit.DAYS.between(dateStart, dateEnd) + 1;
    }

    // Проверка будущего плана
    public boolean isFuture() {
        return dateStart.isAfter(LocalDate.now());
    }

    // Проверка прошедшего плана
    public boolean isPast() {
        return dateEnd.isBefore(LocalDate.now());
    }

    @Override
    public String toString() {
        return "Plan{" +
                "id=" + id +
                ", dateStart=" + dateStart +
                ", dateEnd=" + dateEnd +
                ", duration=" + getDurationInDays() + " дней" +
                '}';
    }
}
