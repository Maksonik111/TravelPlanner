package com.student.travel_planner.service;

import com.student.travel_planner.model.Review;
import com.student.travel_planner.model.ReviewStatus;
import com.student.travel_planner.model.Route;
import com.student.travel_planner.model.User;
import com.student.travel_planner.repository.ReviewRepository;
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
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final UserRepository userRepository;
    private final RouteRepository routeRepository;

    // Создать отзыв
    public Review createReview(Review review, Long userId, Long routeId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("Пользователь не найден"));
        Route route = routeRepository.findById(routeId)
                .orElseThrow(() -> new RuntimeException("Маршрут не найден"));

        // Проверить, не оставлял ли пользователь уже отзыв на этот маршрут
        if (reviewRepository.existsByUserIdAndRouteId(userId, routeId)) {
            throw new RuntimeException("Вы уже оставляли отзыв на этот маршрут");
        }

        review.setUser(user);
        review.setRoute(route);
        review.setCreatedAt(LocalDateTime.now());
        review.setStatus(ReviewStatus.PENDING);

        // Валидация рейтинга
        if (review.getRating() < 1 || review.getRating() > 5) {
            throw new RuntimeException("Рейтинг должен быть от 1 до 5");
        }

        return reviewRepository.save(review);
    }

    // Получить все отзывы маршрута
    public List<Review> getRouteReviews(Long routeId) {
        // публично показываем только одобренные
        return reviewRepository.findByRouteIdAndStatus(routeId, ReviewStatus.APPROVED);
    }

    // Для админа: список отзывов по статусу
    public List<Review> getReviewsByStatus(ReviewStatus status) {
        return reviewRepository.findByStatus(status);
    }

    // Для админа: все отзывы
    public List<Review> getAllReviews() {
        return reviewRepository.findAll();
    }

    public Review approve(Long id) {
        Review review = reviewRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Отзыв не найден"));
        review.setStatus(ReviewStatus.APPROVED);
        return reviewRepository.save(review);
    }

    public Review reject(Long id) {
        Review review = reviewRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Отзыв не найден"));
        review.setStatus(ReviewStatus.REJECTED);
        return reviewRepository.save(review);
    }

    // Получить отзыв по ID
    public Optional<Review> getReviewById(Long id) {
        return reviewRepository.findById(id);
    }

    // Обновить отзыв
    public Review updateReview(Long id, Review reviewDetails) {
        Review review = reviewRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Отзыв не найден"));

        // Валидация рейтинга
        if (reviewDetails.getRating() != null) {
            if (reviewDetails.getRating() < 1 || reviewDetails.getRating() > 5) {
                throw new RuntimeException("Рейтинг должен быть от 1 до 5");
            }
            review.setRating(reviewDetails.getRating());
        }

        if (reviewDetails.getComment() != null) {
            review.setComment(reviewDetails.getComment());
        }

        return reviewRepository.save(review);
    }

    // Удалить отзыв
    public void deleteReview(Long id) {
        reviewRepository.deleteById(id);
    }

    // Получить средний рейтинг маршрута
    public Double getRouteAverageRating(Long routeId) {
        Double avg = reviewRepository.findAverageRatingByRouteId(routeId);
        return avg != null ? avg : 0.0;
    }

    // Получить отзывы пользователя
    public List<Review> getUserReviews(Long userId) {
        return reviewRepository.findByUserId(userId);
    }

}
