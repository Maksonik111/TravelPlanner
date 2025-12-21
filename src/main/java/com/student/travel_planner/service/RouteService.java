package com.student.travel_planner.service;

import com.student.travel_planner.model.Route;
import com.student.travel_planner.model.RouteStatus;
import com.student.travel_planner.model.User;
import com.student.travel_planner.repository.RouteRepository;
import com.student.travel_planner.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional
public class RouteService {

    private final RouteRepository routeRepository;
    private final UserRepository userRepository;

    // Создать новый маршрут (по умолчанию уходит на модерацию)
    public Route createRoute(Route route, Long creatorId) {
        User creator = userRepository.findById(creatorId)
                .orElseThrow(() -> new RuntimeException("Пользователь не найден"));

        route.setCreatedBy(creator);
        if (route.getStatus() == null) {
            route.setStatus(RouteStatus.PENDING);
        }
        return routeRepository.save(route);
    }

    // Получить все маршруты
    public List<Route> getAllRoutes() {
        return routeRepository.findAll();
    }

    public List<Route> getRoutesByStatus(RouteStatus status) {
        return routeRepository.findByStatus(status);
    }

    public Route setStatus(Long routeId, RouteStatus status) {
        Route route = routeRepository.findById(routeId)
                .orElseThrow(() -> new RuntimeException("Маршрут не найден"));
        route.setStatus(status);
        return routeRepository.save(route);
    }

    // Получить избранные маршруты пользователя
    public List<Route> getFavoriteRoutes(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("Пользователь не найден"));
        return user.getFavoriteRoutes();
    }

    // Получить маршрут по ID
    public Optional<Route> getRouteById(Long id) {
        return routeRepository.findById(id);
    }

    // Обновить маршрут
    public Route updateRoute(Long id, Route routeDetails) {
        Route route = routeRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Маршрут не найден"));

        route.setTitle(routeDetails.getTitle());
        route.setDescription(routeDetails.getDescription());
        route.setLocation(routeDetails.getLocation());
        route.setCoordinates(routeDetails.getCoordinates());
        route.setDurationDays(routeDetails.getDurationDays());
        route.setPrice(routeDetails.getPrice());

        return routeRepository.save(route);
    }

    // Удалить маршрут
    public void deleteRoute(Long id) {
        routeRepository.deleteById(id);
    }

    // Найти маршруты по местоположению
    public List<Route> findRoutesByLocation(String location) {
        return routeRepository.findByLocationContainingIgnoreCase(location);
    }

    // Найти маршруты по максимальной цене
    public List<Route> findRoutesByMaxPrice(Double maxPrice) {
        return routeRepository.findByPriceLessThanEqual(maxPrice);
    }

    public List<Route> findApprovedRoutesByLocation(String location) {
        return routeRepository.findByLocationContainingIgnoreCase(location)
                .stream()
                .filter(r -> r.getStatus() == RouteStatus.APPROVED)
                .toList();
    }

    public List<Route> findApprovedRoutesByMaxPrice(Double maxPrice) {
        return routeRepository.findByPriceLessThanEqual(maxPrice)
                .stream()
                .filter(r -> r.getStatus() == RouteStatus.APPROVED)
                .toList();
    }

    // Найти маршруты создателя
    public List<Route> findRoutesByCreator(Long creatorId) {
        return routeRepository.findByCreatedById(creatorId);
    }
}
