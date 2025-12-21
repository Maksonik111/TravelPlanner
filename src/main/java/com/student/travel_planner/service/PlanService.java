package com.student.travel_planner.service;

import com.student.travel_planner.model.Plan;
import com.student.travel_planner.model.Route;
import com.student.travel_planner.model.User;
import com.student.travel_planner.repository.PlanRepository;
import com.student.travel_planner.repository.RouteRepository;
import com.student.travel_planner.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional
public class PlanService {

    private final PlanRepository planRepository;
    private final RouteRepository routeRepository;
    private final UserRepository userRepository;

    // Создать план
    public Plan createPlan(Plan plan, Long userId, Long routeId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("Пользователь не найден"));
        Route route = routeRepository.findById(routeId)
                .orElseThrow(() -> new RuntimeException("Маршрут не найден"));

        plan.setUser(user);
        plan.setRoute(route);

        return planRepository.save(plan);
    }

    // Получить все планы пользователя
    public List<Plan> getUserPlans(Long userId) {
        return planRepository.findByUserId(userId);
    }

    // Получить план по ID
    public Optional<Plan> getPlanById(Long id) {
        return planRepository.findById(id);
    }

    // Обновить план (без смены маршрута)
    public Plan updatePlan(Long id, Plan planDetails) {
        Plan plan = planRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("План не найден"));

        plan.setDateStart(planDetails.getDateStart());
        plan.setDateEnd(planDetails.getDateEnd());
        plan.setDetails(planDetails.getDetails());

        return planRepository.save(plan);
    }

    // Обновить план (с возможной сменой маршрута)
    public Plan updatePlan(Long id, Plan planDetails, Long routeId) {
        Plan plan = planRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("План не найден"));

        Route route = routeRepository.findById(routeId)
                .orElseThrow(() -> new RuntimeException("Маршрут не найден"));

        plan.setRoute(route);
        plan.setDateStart(planDetails.getDateStart());
        plan.setDateEnd(planDetails.getDateEnd());
        plan.setDetails(planDetails.getDetails());

        return planRepository.save(plan);
    }

    // Удалить план
    public void deletePlan(Long id) {
        planRepository.deleteById(id);
    }

    // Найти планы по диапазону дат
    public List<Plan> findPlansByDateRange(LocalDate start, LocalDate end) {
        return planRepository.findByDateStartBetween(start, end);
    }

    // Найти планы по маршруту
    public List<Plan> findPlansByRoute(Long routeId) {
        return planRepository.findByRouteId(routeId);
    }
}
