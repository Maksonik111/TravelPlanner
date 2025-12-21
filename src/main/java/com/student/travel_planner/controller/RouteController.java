package com.student.travel_planner.controller;

import com.student.travel_planner.model.Route;
import com.student.travel_planner.model.RouteStatus;
import com.student.travel_planner.model.User;
import com.student.travel_planner.service.GeoService;
import com.student.travel_planner.service.RouteService;
import com.student.travel_planner.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Optional;

import static org.springframework.http.MediaType.APPLICATION_JSON_VALUE;

@Controller
@RequiredArgsConstructor
@RequestMapping("/routes")
public class RouteController {

    private final RouteService routeService;
    private final UserService userService;
    private final GeoService geoService;

    @PreAuthorize("isAuthenticated()")
    @PostMapping("/{id}/favorite")
    public String toggleFavorite(@PathVariable Long id, Authentication authentication, RedirectAttributes ra) {
        User user = userService.findByUsername(authentication.getName())
                .orElseThrow(() -> new RuntimeException("Пользователь не найден"));
        Route route = routeService.getRouteById(id)
                .orElseThrow(() -> new RuntimeException("Маршрут не найден"));

        if (user.getFavoriteRoutes().contains(route)) {
            userService.removeFavoriteRoute(user.getId(), route.getId());
            ra.addFlashAttribute("success", "Маршрут удален из избранного");
        } else {
            userService.addFavoriteRoute(user.getId(), route.getId());
            ra.addFlashAttribute("success", "Маршрут добавлен в избранное");
        }

        return "redirect:/routes/" + id;
    }

    @GetMapping
    public String list(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Double maxPrice,
            @RequestParam(required = false) Boolean myRoutes,
            @RequestParam(required = false) Boolean favorite,
            Model model,
            Authentication authentication
    ) {
        List<Route> routes;
        User user = null;
        if (authentication != null && authentication.isAuthenticated()) {
            user = userService.findByUsername(authentication.getName()).orElse(null);
        }

        if (favorite != null && favorite && user != null) {
            routes = routeService.getFavoriteRoutes(user.getId());
        } else if (myRoutes != null && myRoutes && user != null && user.getRole() != null && (user.getRole().name().equals("ROLE_PLANNER") || user.getRole().name().equals("ROLE_ADMIN"))) {
            routes = routeService.findRoutesByCreator(user.getId());
        } else if (q != null && !q.isBlank()) {
            boolean isAdmin = user != null && user.getRole() != null && user.getRole().name().equals("ROLE_ADMIN");
            routes = isAdmin ? routeService.findRoutesByLocation(q) : routeService.findApprovedRoutesByLocation(q);
        } else if (maxPrice != null) {
            boolean isAdmin = user != null && user.getRole() != null && user.getRole().name().equals("ROLE_ADMIN");
            routes = isAdmin ? routeService.findRoutesByMaxPrice(maxPrice) : routeService.findApprovedRoutesByMaxPrice(maxPrice);
        } else {
            // Публично показываем только одобренные маршруты.
            // Исключение: админ видит всё, планировщик может видеть свои.
            boolean isAdmin = user != null && user.getRole() != null && user.getRole().name().equals("ROLE_ADMIN");
            boolean isPlanner = user != null && user.getRole() != null && user.getRole().name().equals("ROLE_PLANNER");

            if (isAdmin) {
                routes = routeService.getAllRoutes();
            } else if (isPlanner) {
                routes = routeService.getRoutesByStatus(RouteStatus.APPROVED);
            } else {
                routes = routeService.getRoutesByStatus(RouteStatus.APPROVED);
            }
        }

        model.addAttribute("routes", routes);
        model.addAttribute("q", q);
        model.addAttribute("maxPrice", maxPrice);
        model.addAttribute("myRoutes", myRoutes);

        // Добавляем информацию о текущем пользователе для фильтрации
        if (user != null && user.getRole() != null && user.getRole().name().equals("ROLE_PLANNER")) {
            model.addAttribute("isPlanner", true);
        }
        if (user != null && user.getRole() != null && user.getRole().name().equals("ROLE_ADMIN")) {
            model.addAttribute("isAdmin", true);
        }

        return "routes/list";
    }

    @GetMapping("/{id}")
    public String details(@PathVariable Long id, Model model, Authentication authentication) {
        Route route = routeService.getRouteById(id)
                .orElseThrow(() -> new RuntimeException("Маршрут не найден"));

        // В шаблоне отрисовываем маркер и карту через Leaflet.
        model.addAttribute("route", route);

        // Подключаем Leaflet
        model.addAttribute("loadLeaflet", true);

        if (authentication != null && authentication.isAuthenticated()) {
            User user = userService.findByUsername(authentication.getName())
                    .orElseThrow(() -> new RuntimeException("Пользователь не найден"));
            boolean isFavorite = user.getFavoriteRoutes().contains(route);
            model.addAttribute("isFavorite", isFavorite);
        }

        return "routes/details";
    }

    // Страница создания маршрута (только Planner и Admin)
    @PreAuthorize("hasAnyRole('PLANNER', 'ADMIN')")
    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("route", new Route());
        // В форме показываем превью на карте (Leaflet)
        model.addAttribute("loadLeaflet", true);
        return "routes/form";
    }

    @PreAuthorize("hasAnyRole('PLANNER', 'ADMIN')")
    @PostMapping
    public String create(
            @ModelAttribute Route route,
            Authentication authentication,
            RedirectAttributes ra
    ) {
        String username = authentication.getName();
        User creator = userService.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("Пользователь не найден"));

        // Если координаты не заданы, пробуем геокодировать по локации
        // GeoService умеет обращаться к OpenRouter, поэтому шанс найти координаты выше
        if ((route.getCoordinates() == null || route.getCoordinates().isBlank())
                && route.getLocation() != null && !route.getLocation().isBlank()) {
            Optional<double[]> geo = geoService.geocode(route.getLocation());
            if (geo.isPresent()) {
                double[] a = geo.get();
                route.setCoordinates(a[0] + "," + a[1]);
            } else {
                // Дадим явную подсказку пользователю: иначе на карте будет дефолтная точка
                ra.addFlashAttribute("error", "Не удалось определить координаты по локации. Укажите координаты вручную (lat,lon). ");
            }
        }

        routeService.createRoute(route, creator.getId());
        ra.addFlashAttribute("success", "Маршрут создан");
        return "redirect:/routes";
    }

    @PreAuthorize("hasAnyRole('PLANNER', 'ADMIN')")
    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Authentication authentication, Model model) {
        Route route = routeService.getRouteById(id)
                .orElseThrow(() -> new RuntimeException("Маршрут не найден"));

        // Проверка, что редактировать может только создатель или админ
        boolean isOwner = route.getCreatedBy().getUsername().equals(authentication.getName());
        boolean isAdmin = authentication.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        if (!isOwner && !isAdmin) {
            return "redirect:/access-denied";
        }

        model.addAttribute("route", route);
        // В форме показываем превью на карте (Leaflet)
        model.addAttribute("loadLeaflet", true);
        return "routes/form";
    }

    // Геокодинг по строке локации
    @PreAuthorize("hasAnyRole('PLANNER', 'ADMIN')")
    @GetMapping(value = "/geocode", produces = APPLICATION_JSON_VALUE)
    @ResponseBody
    public java.util.Map<String, Object> geocode(@RequestParam String q) {
        String query = (q == null) ? "" : q.trim();
        if (query.isBlank()) {
            return java.util.Map.of("ok", false, "error", "Пустой запрос");
        }

        Optional<double[]> geo = geoService.geocode(query);
        if (geo.isEmpty()) {
            return java.util.Map.of("ok", false, "error", "Не удалось найти координаты");
        }

        double[] a = geo.get();
        return java.util.Map.of(
                "ok", true,
                "lat", a[0],
                "lon", a[1]
        );
    }

    @PreAuthorize("hasAnyRole('PLANNER', 'ADMIN')")
    @PostMapping("/{id}")
    public String update(@PathVariable Long id, @ModelAttribute Route route, Authentication authentication, RedirectAttributes ra) {
        Route existing = routeService.getRouteById(id)
                .orElseThrow(() -> new RuntimeException("Маршрут не найден"));

        // Проверка, что обновлять может только создатель или админ
        boolean isOwner = existing.getCreatedBy().getUsername().equals(authentication.getName());
        boolean isAdmin = authentication.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        if (!isOwner && !isAdmin) {
            return "redirect:/access-denied";
        }

        // Если координаты не заданы, пробуем геокодировать по локации через OpenRouter
        if ((route.getCoordinates() == null || route.getCoordinates().isBlank()) && route.getLocation() != null && !route.getLocation().isBlank()) {
            Optional<double[]> geo = geoService.geocode(route.getLocation());
            if (geo.isPresent()) {
                double[] a = geo.get();
                route.setCoordinates(a[0] + "," + a[1]);
            } else {
                ra.addFlashAttribute("error", "Не удалось определить координаты по локации. Укажите координаты вручную (lat,lon). ");
            }
        }

        routeService.updateRoute(id, route);
        ra.addFlashAttribute("success", "Маршрут обновлён");
        return "redirect:/routes/" + id;
    }

    @PreAuthorize("hasAnyRole('PLANNER', 'ADMIN')")
    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, Authentication authentication, RedirectAttributes ra) {
        Route route = routeService.getRouteById(id)
                .orElseThrow(() -> new RuntimeException("Маршрут не найден"));

        // Проверка, что удалять может только создатель или админ
        boolean isOwner = route.getCreatedBy().getUsername().equals(authentication.getName());
        boolean isAdmin = authentication.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        if (!isOwner && !isAdmin) {
            return "redirect:/access-denied";
        }

        routeService.deleteRoute(id);
        ra.addFlashAttribute("success", "Маршрут удалён");
        return "redirect:/routes";
    }
}
