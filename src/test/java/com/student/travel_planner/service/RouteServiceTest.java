package com.student.travel_planner.service;

import com.student.travel_planner.model.Route;
import com.student.travel_planner.model.RouteStatus;
import com.student.travel_planner.model.User;
import com.student.travel_planner.repository.RouteRepository;
import com.student.travel_planner.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RouteServiceTest {

    @Mock
    private RouteRepository routeRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private RouteService routeService;

    private User creator;
    private Route route;

    @BeforeEach
    void setUp() {
        creator = new User();
        creator.setId(1L);
        creator.setUsername("creator");

        route = new Route();
        route.setId(10L);
        route.setTitle("Test Route");
        route.setLocation("Paris");
        route.setPrice(100.0);
        route.setStatus(RouteStatus.PENDING);
    }

    // --- createRoute tests ---

    @Test
    void createRoute_Success_SetsPendingStatus() {
        when(userRepository.findById(creator.getId())).thenReturn(Optional.of(creator));
        when(routeRepository.save(any(Route.class))).thenReturn(route);

        Route createdRoute = routeService.createRoute(route, creator.getId());

        assertNotNull(createdRoute);
        assertEquals(creator, createdRoute.getCreatedBy());
        assertEquals(RouteStatus.PENDING, createdRoute.getStatus());
        verify(routeRepository, times(1)).save(route);
    }

    @Test
    void createRoute_CreatorNotFound_ThrowsException() {
        when(userRepository.findById(creator.getId())).thenReturn(Optional.empty());

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            routeService.createRoute(route, creator.getId());
        });

        assertEquals("Пользователь не найден", exception.getMessage());
        verify(routeRepository, never()).save(any(Route.class));
    }

    // --- setStatus tests ---

    @Test
    void setStatus_Success() {
        when(routeRepository.findById(route.getId())).thenReturn(Optional.of(route));
        when(routeRepository.save(route)).thenReturn(route);

        Route updatedRoute = routeService.setStatus(route.getId(), RouteStatus.APPROVED);

        assertEquals(RouteStatus.APPROVED, updatedRoute.getStatus());
        verify(routeRepository, times(1)).save(route);
    }

    @Test
    void setStatus_RouteNotFound_ThrowsException() {
        when(routeRepository.findById(route.getId())).thenReturn(Optional.empty());

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            routeService.setStatus(route.getId(), RouteStatus.APPROVED);
        });

        assertEquals("Маршрут не найден", exception.getMessage());
        verify(routeRepository, never()).save(any(Route.class));
    }

    // --- updateRoute tests ---

    @Test
    void updateRoute_Success() {
        Route routeDetails = new Route();
        routeDetails.setTitle("New Title");
        routeDetails.setDescription("New Desc");
        routeDetails.setLocation("London");
        routeDetails.setPrice(200.0);

        when(routeRepository.findById(route.getId())).thenReturn(Optional.of(route));
        when(routeRepository.save(route)).thenReturn(route);

        Route updatedRoute = routeService.updateRoute(route.getId(), routeDetails);

        assertEquals("New Title", updatedRoute.getTitle());
        assertEquals("London", updatedRoute.getLocation());
        assertEquals(200.0, updatedRoute.getPrice());
        verify(routeRepository, times(1)).save(route);
    }

    @Test
    void updateRoute_RouteNotFound_ThrowsException() {
        Route routeDetails = new Route();
        when(routeRepository.findById(route.getId())).thenReturn(Optional.empty());

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            routeService.updateRoute(route.getId(), routeDetails);
        });

        assertEquals("Маршрут не найден", exception.getMessage());
        verify(routeRepository, never()).save(any(Route.class));
    }

    // --- findApprovedRoutesByLocation tests ---

    @Test
    void findApprovedRoutesByLocation_FiltersByStatus() {
        Route approvedRoute = new Route();
        approvedRoute.setId(11L);
        approvedRoute.setLocation("Paris");
        approvedRoute.setStatus(RouteStatus.APPROVED);

        Route pendingRoute = new Route();
        pendingRoute.setId(12L);
        pendingRoute.setLocation("Paris");
        pendingRoute.setStatus(RouteStatus.PENDING);

        when(routeRepository.findByLocationContainingIgnoreCase("Paris"))
                .thenReturn(Arrays.asList(approvedRoute, pendingRoute));

        List<Route> approvedRoutes = routeService.findApprovedRoutesByLocation("Paris");

        assertEquals(1, approvedRoutes.size());
        assertEquals(approvedRoute.getId(), approvedRoutes.get(0).getId());
        assertEquals(RouteStatus.APPROVED, approvedRoutes.get(0).getStatus());
    }

    // --- findApprovedRoutesByMaxPrice tests ---

    @Test
    void findApprovedRoutesByMaxPrice_FiltersByStatusAndPrice() {
        Route approvedRouteCheap = new Route();
        approvedRouteCheap.setId(11L);
        approvedRouteCheap.setPrice(50.0);
        approvedRouteCheap.setStatus(RouteStatus.APPROVED);

        Route approvedRouteExpensive = new Route();
        approvedRouteExpensive.setId(12L);
        approvedRouteExpensive.setPrice(150.0);
        approvedRouteExpensive.setStatus(RouteStatus.APPROVED);

        Route pendingRouteCheap = new Route();
        pendingRouteCheap.setId(13L);
        pendingRouteCheap.setPrice(50.0);
        pendingRouteCheap.setStatus(RouteStatus.PENDING);

        when(routeRepository.findByPriceLessThanEqual(100.0))
                .thenReturn(Arrays.asList(approvedRouteCheap, pendingRouteCheap));

        List<Route> approvedRoutes = routeService.findApprovedRoutesByMaxPrice(100.0);

        assertEquals(1, approvedRoutes.size());
        assertEquals(approvedRouteCheap.getId(), approvedRoutes.get(0).getId());
        assertEquals(RouteStatus.APPROVED, approvedRoutes.get(0).getStatus());
    }
}
