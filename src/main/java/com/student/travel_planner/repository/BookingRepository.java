package com.student.travel_planner.repository;

import com.student.travel_planner.model.Booking;
import com.student.travel_planner.model.BookingStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface BookingRepository extends JpaRepository<Booking, Long> {
    // Найти бронирования по пользователю
    List<Booking> findByUserId(Long userId);

    // Найти бронирования по маршруту
    List<Booking> findByRouteId(Long routeId);

    // Найти бронирования по маршрутам конкретного создателя (Planner)
    List<Booking> findByRouteCreatedById(Long createdById);

    // Найти бронирования по статусу
    List<Booking> findByStatus(BookingStatus status);

    // Найти активные бронирования пользователя
    List<Booking> findByUserIdAndStatus(Long userId, BookingStatus status);

    // Найти бронирования за определенный период
    List<Booking> findByBookedAtBetween(LocalDateTime start, LocalDateTime end);

    // Проверить, существует ли уже бронирование для этого маршрута и пользователя
    boolean existsByUserIdAndRouteId(Long userId, Long routeId);

    // Найти бронирование по пользователю и маршруту
    Optional<Booking> findByUserIdAndRouteId(Long userId, Long routeId);
}
