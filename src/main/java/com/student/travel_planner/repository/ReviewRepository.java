package com.student.travel_planner.repository;

import com.student.travel_planner.model.Review;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ReviewRepository extends JpaRepository<Review, Long> {
    // Найти отзывы по маршруту
    List<Review> findByRouteId(Long routeId);

    // Найти отзывы по маршруту по статусу
    List<Review> findByRouteIdAndStatus(Long routeId, com.student.travel_planner.model.ReviewStatus status);

    List<Review> findByStatus(com.student.travel_planner.model.ReviewStatus status);

    // Найти отзывы по пользователю
    List<Review> findByUserId(Long userId);

    // Найти отзывы с определенным рейтингом или выше
    List<Review> findByRatingGreaterThanEqual(Integer minRating);

    // Проверить, оставлял ли пользователь отзыв на маршрут
    boolean existsByUserIdAndRouteId(Long userId, Long routeId);

    // Найти отзыв по пользователю и маршруту
    Optional<Review> findByUserIdAndRouteId(Long userId, Long routeId);

    // Получить средний рейтинг маршрута
    @Query("SELECT AVG(r.rating) FROM Review r WHERE r.route.id = :routeId AND r.status = com.student.travel_planner.model.ReviewStatus.APPROVED")
    Double findAverageRatingByRouteId(@Param("routeId") Long routeId);

    @Query("SELECT r FROM Review r WHERE r.route.id = :routeId AND r.status = com.student.travel_planner.model.ReviewStatus.APPROVED ORDER BY r.createdAt DESC")
    List<Review> findLatestReviewsByRouteId(@Param("routeId") Long routeId);
}
