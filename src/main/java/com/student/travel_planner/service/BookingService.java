package com.student.travel_planner.service;

import com.student.travel_planner.model.Booking;
import com.student.travel_planner.model.BookingStatus;
import com.student.travel_planner.model.Route;
import com.student.travel_planner.model.User;
import com.student.travel_planner.repository.BookingRepository;
import com.student.travel_planner.repository.RouteRepository;
import com.student.travel_planner.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional
public class BookingService {

    private final BookingRepository bookingRepository;
    private final UserRepository userRepository;
    private final RouteRepository routeRepository;

    // Создать бронирование маршрута
    public Booking createBooking(Long userId, Long routeId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("Пользователь не найден"));
        Route route = routeRepository.findById(routeId)
                .orElseThrow(() -> new RuntimeException("Маршрут не найден"));

        // Проверить, не забронирован ли уже этот маршрут данным пользователем
        if (bookingRepository.existsByUserIdAndRouteId(userId, routeId)) {
            throw new RuntimeException("Этот маршрут уже забронирован данным пользователем");
        }

        Booking booking = new Booking();
        booking.setUser(user);
        booking.setRoute(route);
        booking.setStatus(BookingStatus.PENDING);
        booking.setBookedAt(LocalDateTime.now());

        return bookingRepository.save(booking);
    }

    // Подтвердить бронирование
    public Booking confirmBooking(Long bookingId) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new RuntimeException("Бронирование не найдено"));

        booking.setStatus(BookingStatus.CONFIRMED);
        return bookingRepository.save(booking);
    }

    // Отменить бронирование
    public Booking cancelBooking(Long bookingId) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new RuntimeException("Бронирование не найдено"));

        booking.setStatus(BookingStatus.CANCELLED);
        return bookingRepository.save(booking);
    }

    // Получить все бронирования пользователя
    public List<Booking> getUserBookings(Long userId) {
        return bookingRepository.findByUserId(userId);
    }

    // Получить бронирования по маршрутам, созданным конкретным пользователем (Planner)
    public List<Booking> getBookingsForCreatorRoutes(Long creatorId) {
        return bookingRepository.findByRouteCreatedById(creatorId);
    }

    // Получить бронирование по ID
    public Optional<Booking> getBookingById(Long id) {
        return bookingRepository.findById(id);
    }

    // Получить все бронирования (Admin)
    public List<Booking> getAllBookings() {
        return bookingRepository.findAll();
    }

    // Получить бронирования по статусу
    public List<Booking> getBookingsByStatus(BookingStatus status) {
        return bookingRepository.findByStatus(status);
    }

    // Установить статус бронирования (Admin)
    public Booking setStatus(Long bookingId, BookingStatus status) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new RuntimeException("Бронирование не найдено"));

        // Оплаченные (CONFIRMED) бронирования нельзя редактировать
        if (booking.getStatus() == BookingStatus.CONFIRMED) {
            throw new IllegalStateException("Нельзя изменять оплаченные бронирования");
        }

        booking.setStatus(status);
        return bookingRepository.save(booking);
    }

    // Удалить бронирование
    public void deleteBooking(Long id) {
        Booking booking = bookingRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Бронирование не найдено"));

        // Оплаченные (CONFIRMED) бронирования нельзя удалять
        if (booking.getStatus() == BookingStatus.CONFIRMED) {
            throw new IllegalStateException("Нельзя удалять оплаченные бронирования");
        }

        bookingRepository.delete(booking);
    }

    // Проверить доступность маршрута для бронирования
    public boolean isRouteAvailableForBooking(Long routeId) {
        List<Booking> bookings = bookingRepository.findByRouteId(routeId);
        return bookings.stream()
                .noneMatch(b -> b.getStatus() == BookingStatus.CONFIRMED);
    }
}
