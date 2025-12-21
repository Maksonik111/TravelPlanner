package com.student.travel_planner.controller;

import com.student.travel_planner.model.Review;
import com.student.travel_planner.model.User;
import com.student.travel_planner.service.ReviewService;
import com.student.travel_planner.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Objects;

@Controller
@RequiredArgsConstructor
@RequestMapping("/reviews")
public class ReviewController {

    private final ReviewService reviewService;
    private final UserService userService;

    // Список отзывов маршрута
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/route/{routeId}")
    public String routeReviews(@PathVariable Long routeId, Model model) {
        List<Review> reviews = reviewService.getRouteReviews(routeId);
        Double avg = reviewService.getRouteAverageRating(routeId);
        model.addAttribute("reviews", reviews);
        model.addAttribute("avg", avg);
        model.addAttribute("routeId", routeId);
        return "reviews/list";
    }

    // Форма добавления отзыва
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/route/{routeId}/new")
    public String createForm(@PathVariable Long routeId, Model model) {
        model.addAttribute("routeId", routeId);
        model.addAttribute("review", new Review());
        return "reviews/form";
    }

    // Создание отзыва
    @PreAuthorize("isAuthenticated()")
    @PostMapping
    public String create(@RequestParam Long routeId,
                         @RequestParam Integer rating,
                         @RequestParam(required = false) String comment,
                         Authentication authentication,
                         RedirectAttributes ra) {
        User user = userService.findByUsername(authentication.getName())
                .orElseThrow(() -> new RuntimeException("Пользователь не найден"));

        Review review = new Review();
        review.setRating(rating);
        review.setComment(comment);

        reviewService.createReview(review, user.getId(), routeId);
        ra.addFlashAttribute("success", "Отзыв отправлен на модерацию");
        return "redirect:/reviews/route/" + routeId;
    }

    // Форма редактирования (владелец/админ)
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id,
                           Authentication authentication,
                           Model model) {
        Review review = reviewService.getReviewById(id)
                .orElseThrow(() -> new RuntimeException("Отзыв не найден"));

        User user = userService.findByUsername(authentication.getName())
                .orElseThrow(() -> new RuntimeException("Пользователь не найден"));

        boolean isOwner = Objects.equals(review.getUser().getId(), user.getId());
        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));

        if (!isOwner && !isAdmin) {
            return "redirect:/access-denied";
        }

        model.addAttribute("review", review);
        model.addAttribute("routeId", review.getRoute().getId());
        model.addAttribute("editMode", true);
        return "reviews/form";
    }

    // Обновление (владелец/админ)
    @PreAuthorize("isAuthenticated()")
    @PostMapping("/{id}")
    public String update(@PathVariable Long id,
                         @RequestParam Integer rating,
                         @RequestParam(required = false) String comment,
                         Authentication authentication,
                         RedirectAttributes ra) {

        Review review = reviewService.getReviewById(id)
                .orElseThrow(() -> new RuntimeException("Отзыв не найден"));

        User user = userService.findByUsername(authentication.getName())
                .orElseThrow(() -> new RuntimeException("Пользователь не найден"));

        boolean isOwner = Objects.equals(review.getUser().getId(), user.getId());
        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));

        if (!isOwner && !isAdmin) {
            return "redirect:/access-denied";
        }

        Review patch = new Review();
        patch.setRating(rating);
        patch.setComment(comment);
        reviewService.updateReview(id, patch);

        ra.addFlashAttribute("success", "Отзыв обновлён");
        return "redirect:/reviews/route/" + review.getRoute().getId();
    }

    // Удаление (владелец/админ)
    @PreAuthorize("isAuthenticated()")
    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id,
                         @RequestParam Long routeId,
                         Authentication authentication,
                         RedirectAttributes ra) {
        User user = userService.findByUsername(authentication.getName())
                .orElseThrow(() -> new RuntimeException("Пользователь не найден"));

        Review review = reviewService.getReviewById(id)
                .orElseThrow(() -> new RuntimeException("Отзыв не найден"));

        boolean isOwner = review.getUser().getId().equals(user.getId());
        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));

        if (!isOwner && !isAdmin) {
            ra.addFlashAttribute("error", "Недостаточно прав для удаления отзыва");
            return "redirect:/reviews/route/" + routeId;
        }

        reviewService.deleteReview(id);
        ra.addFlashAttribute("success", "Отзыв удалён");
        return "redirect:/reviews/route/" + routeId;
    }
}
