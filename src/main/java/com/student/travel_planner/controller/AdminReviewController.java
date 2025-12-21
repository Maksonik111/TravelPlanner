package com.student.travel_planner.controller;

import com.student.travel_planner.model.ReviewStatus;
import com.student.travel_planner.service.ReviewService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequiredArgsConstructor
@RequestMapping("/admin/reviews")
@PreAuthorize("hasRole('ADMIN')")
public class AdminReviewController {

    private final ReviewService reviewService;

    @GetMapping
    public String list(
            @RequestParam(value = "status", required = false) ReviewStatus status,
            Model model
    ) {
        if (status != null) {
            model.addAttribute("reviews", reviewService.getReviewsByStatus(status));
        } else {
            model.addAttribute("reviews", reviewService.getAllReviews());
        }

        model.addAttribute("statuses", ReviewStatus.values());
        model.addAttribute("statusFilter", status);

        return "admin/reviews";
    }

    @PostMapping("/{id}/approve")
    public String approve(@PathVariable Long id, RedirectAttributes ra) {
        reviewService.approve(id);
        ra.addFlashAttribute("success", "Отзыв одобрен");
        return "redirect:/admin/reviews";
    }

    @PostMapping("/{id}/reject")
    public String reject(@PathVariable Long id, RedirectAttributes ra) {
        reviewService.reject(id);
        ra.addFlashAttribute("success", "Отзыв отклонён");
        return "redirect:/admin/reviews";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes ra) {
        reviewService.deleteReview(id);
        ra.addFlashAttribute("success", "Отзыв удалён");
        return "redirect:/admin/reviews";
    }

    @GetMapping("/{id}/edit")
    public String edit(@PathVariable Long id) {
        // используем существующую форму отзыва
        return "redirect:/reviews/" + id + "/edit";
    }
}
