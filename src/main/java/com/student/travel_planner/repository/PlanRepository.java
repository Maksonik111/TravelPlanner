package com.student.travel_planner.repository;

import com.student.travel_planner.model.Plan;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface PlanRepository extends JpaRepository<Plan, Long> {
    // Найти планы по пользователю
    List<Plan> findByUserId(Long userId);

    // Найти планы по маршруту
    List<Plan> findByRouteId(Long routeId);

    // Найти планы по дате начала
    List<Plan> findByDateStart(LocalDate dateStart);

    // Найти планы в определенном диапазоне дат
    List<Plan> findByDateStartBetween(LocalDate start, LocalDate end);

}
