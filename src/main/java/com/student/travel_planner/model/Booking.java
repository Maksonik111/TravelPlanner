package com.student.travel_planner.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "bookings",
        uniqueConstraints = {
                @UniqueConstraint(name = "uq_bookings_user_route", columnNames = {"user_id", "route_id"})
        },
        indexes = {
                @Index(name = "idx_bookings_user", columnList = "user_id"),
                @Index(name = "idx_bookings_route", columnList = "route_id"),
                @Index(name = "idx_bookings_status", columnList = "status"),
                @Index(name = "idx_bookings_booked_at", columnList = "booked_at")
        }
)
public class Booking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "route_id", nullable = false)
    private Route route;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private BookingStatus status = BookingStatus.PENDING;

    @Column(nullable = false)
    private LocalDateTime bookedAt = LocalDateTime.now();

    // Конструкторы
    public Booking() {
    }

    public Booking(User user, Route route) {
        this.user = user;
        this.route = route;
    }

    // Геттеры
    public Long getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public Route getRoute() {
        return route;
    }

    public BookingStatus getStatus() {
        return status;
    }

    public LocalDateTime getBookedAt() {
        return bookedAt;
    }

    // Сеттеры
    public void setId(Long id) {
        this.id = id;
    }

    public void setUser(User user) {
        this.user = user;
        if (user != null && !user.getBookings().contains(this)) {
            user.getBookings().add(this);
        }
    }

    public void setRoute(Route route) {
        this.route = route;
        if (route != null && !route.getBookings().contains(this)) {
            route.getBookings().add(this);
        }
    }

    public void setStatus(BookingStatus status) {
        this.status = status;
    }

    public void setBookedAt(LocalDateTime bookedAt) {
        this.bookedAt = bookedAt;
    }

    // Методы для управления статусом
    public void confirm() {
        if (this.status == BookingStatus.PENDING) {
            this.status = BookingStatus.CONFIRMED;
        }
    }

    public void cancel() {
        if (this.status == BookingStatus.PENDING || this.status == BookingStatus.CONFIRMED) {
            this.status = BookingStatus.CANCELLED;
        }
    }

    public void complete() {
        if (this.status == BookingStatus.CONFIRMED) {
            this.status = BookingStatus.COMPLETED;
        }
    }

    // Проверка статусов
    public boolean isPending() {
        return this.status == BookingStatus.PENDING;
    }

    public boolean isConfirmed() {
        return this.status == BookingStatus.CONFIRMED;
    }

    public boolean isCancelled() {
        return this.status == BookingStatus.CANCELLED;
    }

    public boolean isCompleted() {
        return this.status == BookingStatus.COMPLETED;
    }

    @Override
    public String toString() {
        return "Booking{" +
                "id=" + id +
                ", status=" + status +
                ", bookedAt=" + bookedAt +
                '}';
    }
}
