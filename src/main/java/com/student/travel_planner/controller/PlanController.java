package com.student.travel_planner.controller;

import com.student.travel_planner.dto.ai.TripPreferencesDto;
import com.student.travel_planner.model.Plan;
import com.student.travel_planner.model.Route;
import com.student.travel_planner.model.User;
import com.student.travel_planner.service.AIService;
import com.student.travel_planner.service.PlanService;
import com.student.travel_planner.service.RouteService;
import com.student.travel_planner.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.List;

@Controller
@RequiredArgsConstructor
@RequestMapping("/plans")
public class PlanController {

    private final PlanService planService;
    private final RouteService routeService;
    private final UserService userService;
    private final AIService aiService;

    @PreAuthorize("isAuthenticated()")
    @GetMapping
    public String myPlans(Authentication authentication, Model model) {
        User user = userService.findByUsername(authentication.getName())
                .orElseThrow(() -> new RuntimeException("Пользователь не найден"));

        List<Plan> plans = planService.getUserPlans(user.getId());
        model.addAttribute("plans", plans);
        return "plans/list";
    }

    @PreAuthorize("isAuthenticated()")
    @GetMapping("/new")
    public String createForm(@RequestParam(required = false) Long routeId, Model model) {
        model.addAttribute("plan", new Plan());
        model.addAttribute("routes", routeService.getAllRoutes());
        model.addAttribute("routeId", routeId);
        return "plans/form";
    }

    @PreAuthorize("isAuthenticated()")
    @PostMapping
    public String create(
            @RequestParam Long routeId,
            @RequestParam String dateStart,
            @RequestParam String dateEnd,
            @RequestParam(required = false) String details,
            Authentication authentication,
            RedirectAttributes ra
    ) {
        User user = userService.findByUsername(authentication.getName())
                .orElseThrow(() -> new RuntimeException("Пользователь не найден"));

        Plan plan = new Plan();
        plan.setDateStart(LocalDate.parse(dateStart));
        plan.setDateEnd(LocalDate.parse(dateEnd));

        if (plan.getDateEnd().isBefore(plan.getDateStart())) {
            ra.addFlashAttribute("error", "Дата окончания не может быть раньше даты начала");
            return "redirect:/plans/new?routeId=" + routeId;
        }
        long daysBetween = java.time.temporal.ChronoUnit.DAYS.between(plan.getDateStart(), plan.getDateEnd());
        if (daysBetween >= 14) {
            ra.addFlashAttribute("error", "Максимальная продолжительность плана — 14 дней.");
            return "redirect:/plans/new?routeId=" + routeId;
        }

        plan.setDetails(details);

        planService.createPlan(plan, user.getId(), routeId);
        ra.addFlashAttribute("success", "План создан");
        return "redirect:/plans";
    }

    @PreAuthorize("isAuthenticated()")
    @GetMapping("/{id}")
    public String details(@PathVariable Long id, Authentication authentication, Model model) {
        Plan plan = planService.getPlanById(id)
                .orElseThrow(() -> new RuntimeException("План не найден"));


        boolean isOwner = plan.getUser().getUsername().equals(authentication.getName());
        boolean isAdmin = authentication.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        if (!isOwner && !isAdmin) {
            return "redirect:/access-denied";
        }

        model.addAttribute("plan", plan);
        model.addAttribute("canEdit", isOwner || isAdmin);

        // Попытка красиво распарсить JSON-план из details
        String details = plan.getDetails();
        try {
            var parsed = aiService.tryParsePlan(details);
            if (parsed.isOk() && parsed.plan() != null) {
                model.addAttribute("aiPlan", parsed.plan());
            } else {
                // Для отладки
                model.addAttribute("aiPlanParseError", parsed.error());
            }

            model.addAttribute("planDetailsPretty", prettyJsonOrNull(parsed.rawJson()));
        } catch (Exception ignored) {
        }

        return "plans/details";
    }

    // Форма редактирования
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Authentication authentication, Model model) {
        Plan plan = planService.getPlanById(id)
                .orElseThrow(() -> new RuntimeException("План не найден"));

        boolean isOwner = plan.getUser().getUsername().equals(authentication.getName());
        boolean isAdmin = authentication.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        if (!isOwner && !isAdmin) {
            return "redirect:/access-denied";
        }

        model.addAttribute("plan", plan);
        model.addAttribute("routes", routeService.getAllRoutes());
        model.addAttribute("routeId", plan.getRoute().getId());
        model.addAttribute("edit", true);
        return "plans/form";
    }

    // Обновление плана
    @PreAuthorize("isAuthenticated()")
    @PostMapping("/{id}")
    public String update(
            @PathVariable Long id,
            @RequestParam Long routeId,
            @RequestParam String dateStart,
            @RequestParam String dateEnd,
            @RequestParam(required = false) String details,
            Authentication authentication,
            RedirectAttributes ra
    ) {
        Plan existing = planService.getPlanById(id)
                .orElseThrow(() -> new RuntimeException("План не найден"));

        boolean isOwner = existing.getUser().getUsername().equals(authentication.getName());
        boolean isAdmin = authentication.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        if (!isOwner && !isAdmin) {
            return "redirect:/access-denied";
        }

        Plan patch = new Plan();
        patch.setDateStart(LocalDate.parse(dateStart));
        patch.setDateEnd(LocalDate.parse(dateEnd));

        if (patch.getDateEnd().isBefore(patch.getDateStart())) {
            ra.addFlashAttribute("error", "Дата окончания не может быть раньше даты начала");
            return "redirect:/plans/" + id + "/edit";
        }

        long daysBetween = java.time.temporal.ChronoUnit.DAYS.between(patch.getDateStart(), patch.getDateEnd());
        if (daysBetween >= 14) {
            ra.addFlashAttribute("error", "Максимальная продолжительность плана — 14 дней.");
            return "redirect:/plans/new?routeId=" + routeId;
        }

        patch.setDetails(details);

        planService.updatePlan(id, patch, routeId);
        ra.addFlashAttribute("success", "План обновлён");
        return "redirect:/plans/" + id;
    }

    @PreAuthorize("isAuthenticated()")
    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, Authentication authentication, RedirectAttributes ra) {
        Plan plan = planService.getPlanById(id)
                .orElseThrow(() -> new RuntimeException("План не найден"));
        boolean isOwner = plan.getUser().getUsername().equals(authentication.getName());
        boolean isAdmin = authentication.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        if (!isOwner && !isAdmin) {
            return "redirect:/access-denied";
        }
        planService.deletePlan(id);
        ra.addFlashAttribute("success", "План удалён");
        return "redirect:/plans";
    }

    // ИИ-генерация деталей плана
    @PreAuthorize("isAuthenticated()")
    @PostMapping("/{id}/ai")
    public String aiGenerate(@PathVariable Long id,
                             @RequestParam(required = false) String preferences,
                             @RequestParam(required = false) String interests,
                             @RequestParam(required = false) String travelPace,
                             @RequestParam(required = false) String budget,
                             @RequestParam(required = false) String withKids,
                             @RequestParam(required = false) String foodPreferences,
                             @RequestParam(required = false) String mobility,
                             @RequestParam(required = false) String freeText,
                             Authentication authentication,
                             RedirectAttributes ra) {
        Plan plan = planService.getPlanById(id)
                .orElseThrow(() -> new RuntimeException("План не найден"));
        boolean isOwner = plan.getUser().getUsername().equals(authentication.getName());
        boolean isAdmin = authentication.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        if (!isOwner && !isAdmin) {
            return "redirect:/access-denied";
        }

        Route route = plan.getRoute();
        int days = plan.getDurationInDays();

        // Совместимость: если старое поле preferences заполнено, используем его как freeText+interests
        String interestsRaw = (interests == null || interests.isBlank()) ? preferences : interests;
        TripPreferencesDto dto = new TripPreferencesDto(
                route.getLocation(),
                Math.max(days, 1),
                interestsRaw == null ? null : java.util.Arrays.stream(interestsRaw.split("[,;]"))
                        .map(String::trim)
                        .filter(s -> !s.isBlank())
                        .limit(10)
                        .toList(),
                travelPace,
                budget,
                withKids,
                foodPreferences,
                mobility,
                (freeText == null || freeText.isBlank()) ? preferences : freeText
        );

        String aiJson = aiService.generatePersonalizedRoute(dto);
        var parsed = aiService.tryParsePlan(aiJson);

        // Сохраняем нормализованный JSON
        if (parsed.isOk() && parsed.plan() != null) {
            plan.setDetails(parsed.rawJson());
            planService.updatePlan(id, plan);
            ra.addFlashAttribute("success", "ИИ-план успешно сгенерирован");
        } else {
            // сохраняем сырьё
            plan.setDetails(aiJson);
            planService.updatePlan(id, plan);
            ra.addFlashAttribute("error", "ИИ вернул неожиданный формат. Сохранил сырой ответ в деталях.");
        }

        return "redirect:/plans/" + id;
    }

    private String prettyJsonOrNull(String json) {
        if (json == null || json.isBlank()) return null;
        try {
            var mapper = new com.fasterxml.jackson.databind.ObjectMapper();
            var node = mapper.readTree(json);
            return mapper.writerWithDefaultPrettyPrinter().writeValueAsString(node);
        } catch (Exception e) {
            return null;
        }
    }
}
