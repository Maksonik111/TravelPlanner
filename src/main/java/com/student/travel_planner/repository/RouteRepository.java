package com.student.travel_planner.repository;

import com.student.travel_planner.model.Route;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

import com.student.travel_planner.model.RouteStatus;

@Repository
public interface RouteRepository extends JpaRepository<Route, Long> {
    // Найти маршруты по местоположению
    List<Route> findByLocationContainingIgnoreCase(String location);

    // Найти маршруты по создателю
    List<Route> findByCreatedById(Long userId);

    // Маршруты на модерации
    List<Route> findByStatus(RouteStatus status);

    // Найти маршруты по цене
    List<Route> findByPriceLessThanEqual(Double maxPrice);

    // Проверить существование маршрута по названию
    boolean existsByTitle(String title);

    // Найти маршрут по названию
    Optional<Route> findByTitle(String title);
}
