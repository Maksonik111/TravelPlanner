package com.student.travel_planner.controller;

import com.student.travel_planner.model.RouteStatus;
import com.student.travel_planner.service.RouteService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequiredArgsConstructor
@RequestMapping("/admin/routes")
@PreAuthorize("hasRole('ADMIN')")
public class AdminRouteController {

    private final RouteService routeService;

    @GetMapping
    public String list(
            @RequestParam(value = "status", required = false) RouteStatus status,
            Model model
    ) {
        if (status != null) {
            model.addAttribute("routes", routeService.getRoutesByStatus(status));
        } else {
            model.addAttribute("routes", routeService.getAllRoutes());
        }

        model.addAttribute("statuses", RouteStatus.values());
        model.addAttribute("statusFilter", status);

        return "admin/routes";
    }

    @PostMapping("/{id}/approve")
    public String approve(@PathVariable Long id, RedirectAttributes ra) {
        routeService.setStatus(id, RouteStatus.APPROVED);
        ra.addFlashAttribute("success", "Маршрут одобрен");
        return "redirect:/admin/routes";
    }

    @PostMapping("/{id}/reject")
    public String reject(@PathVariable Long id, RedirectAttributes ra) {
        routeService.setStatus(id, RouteStatus.REJECTED);
        ra.addFlashAttribute("success", "Маршрут отклонён");
        return "redirect:/admin/routes";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes ra) {
        routeService.deleteRoute(id);
        ra.addFlashAttribute("success", "Маршрут удалён");
        return "redirect:/admin/routes";
    }

    @GetMapping("/{id}/edit")
    public String edit(@PathVariable Long id) {
        return "redirect:/routes/" + id + "/edit";
    }
}
