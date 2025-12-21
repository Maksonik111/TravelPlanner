package com.student.travel_planner.controller;

import com.student.travel_planner.model.BookingStatus;
import com.student.travel_planner.service.BookingService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequiredArgsConstructor
@RequestMapping("/admin/bookings")
@PreAuthorize("hasRole('ADMIN')")
public class AdminBookingController {

    private final BookingService bookingService;

    @GetMapping
    public String all(@RequestParam(value = "status", required = false) BookingStatus status, Model model) {
        if (status != null) {
            model.addAttribute("bookings", bookingService.getBookingsByStatus(status));
        } else {
            model.addAttribute("bookings", bookingService.getAllBookings());
        }

        model.addAttribute("statuses", BookingStatus.values());
        model.addAttribute("statusFilter", status);

        return "admin/bookings";
    }

    @PostMapping("/{id}/status")
    public String setStatus(
            @PathVariable Long id,
            @RequestParam("status") BookingStatus status,
            RedirectAttributes ra
    ) {
        try {
            bookingService.setStatus(id, status);
            ra.addFlashAttribute("success", "Статус бронирования #" + id + " изменён на " + status);
        } catch (IllegalStateException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/bookings";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes ra) {
        try {
            bookingService.deleteBooking(id);
            ra.addFlashAttribute("success", "Бронирование #" + id + " удалено");
        } catch (IllegalStateException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/bookings";
    }
}
