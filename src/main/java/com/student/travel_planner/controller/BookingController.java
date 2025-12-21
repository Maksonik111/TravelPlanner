package com.student.travel_planner.controller;

import com.student.travel_planner.model.Booking;
import com.student.travel_planner.model.User;
import com.student.travel_planner.service.BookingService;
import com.student.travel_planner.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequiredArgsConstructor
@RequestMapping("/bookings")
public class BookingController {

    private final BookingService bookingService;
    private final UserService userService;

    @PreAuthorize("isAuthenticated()")
    @GetMapping
    public String myBookings(Authentication authentication, Model model) {
        User user = userService.findByUsername(authentication.getName())
                .orElseThrow(() -> new RuntimeException("Пользователь не найден"));

        List<Booking> bookings = bookingService.getUserBookings(user.getId());
        model.addAttribute("bookings", bookings);
        model.addAttribute("title", "Мои бронирования");
        return "bookings/list";
    }

    //Бронирования по маршрутам, которые создал текущий пользователь
    @PreAuthorize("hasAnyRole('PLANNER', 'ADMIN')")
    @GetMapping("/my-routes")
    public String bookingsForMyRoutes(Authentication authentication, Model model) {
        User user = userService.findByUsername(authentication.getName())
                .orElseThrow(() -> new RuntimeException("Пользователь не найден"));

        List<Booking> bookings = bookingService.getBookingsForCreatorRoutes(user.getId());
        model.addAttribute("bookings", bookings);
        model.addAttribute("title", "Бронирования моих маршрутов");
        model.addAttribute("forCreatorRoutes", true);
        return "bookings/list";
    }

    @PreAuthorize("isAuthenticated()")
    @PostMapping
    public String create(@RequestParam Long routeId, Authentication authentication, RedirectAttributes ra) {
        User user = userService.findByUsername(authentication.getName())
                .orElseThrow(() -> new RuntimeException("Пользователь не найден"));

        bookingService.createBooking(user.getId(), routeId);
        ra.addFlashAttribute("success", "Бронирование создано");
        return "redirect:/bookings";
    }

    @PreAuthorize("isAuthenticated()")
    @PostMapping("/{id}/cancel")
    public String cancel(@PathVariable Long id, Authentication authentication, RedirectAttributes ra) {
        // Пользователь может отменить свое бронирование
        User user = userService.findByUsername(authentication.getName())
                .orElseThrow(() -> new RuntimeException("Пользователь не найден"));

        Booking booking = bookingService.getBookingById(id)
                .orElseThrow(() -> new RuntimeException("Бронирование не найдено"));
        boolean isOwner = booking.getUser().getId().equals(user.getId());
        boolean isAdmin = authentication.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        if (!isOwner && !isAdmin) {
            return "redirect:/access-denied";
        }

        bookingService.cancelBooking(id);
        ra.addFlashAttribute("success", "Бронирование отменено");
        return "redirect:/bookings";
    }

    @PreAuthorize("isAuthenticated()")
    @PostMapping("/{id}/pay")
    public String pay(@PathVariable Long id, Authentication authentication, RedirectAttributes ra) {
        User user = userService.findByUsername(authentication.getName())
                .orElseThrow(() -> new RuntimeException("Пользователь не найден"));

        Booking booking = bookingService.getBookingById(id)
                .orElseThrow(() -> new RuntimeException("Бронирование не найдено"));
        boolean isOwner = booking.getUser().getId().equals(user.getId());
        boolean isAdmin = authentication.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        if (!isOwner && !isAdmin) {
            return "redirect:/access-denied";
        }

        bookingService.confirmBooking(id);
        ra.addFlashAttribute("success", "Бронирование оплачено и подтверждено");
        return "redirect:/bookings";
    }
}
