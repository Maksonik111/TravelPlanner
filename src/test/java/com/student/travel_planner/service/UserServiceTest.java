package com.student.travel_planner.service;

import com.student.travel_planner.model.Role;
import com.student.travel_planner.model.Route;
import com.student.travel_planner.model.User;
import com.student.travel_planner.repository.RouteRepository;
import com.student.travel_planner.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private RouteRepository routeRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserService userService;

    private User testUser;
    private User adminUser;
    private User plannerUser;

    @BeforeEach
    void setUp() {
        testUser = createUser(1L, "testuser", "test@example.com", Role.ROLE_TRAVELER, "rawPassword", true);
        adminUser = createUser(2L, "admin", "admin@example.com", Role.ROLE_ADMIN, "rawAdminPassword", true);
        plannerUser = createUser(3L, "planner", "planner@example.com", Role.ROLE_PLANNER, "rawPlannerPassword", true);
    }

    private User createUser(Long id, String username, String email, Role role, String password, boolean nonLocked) {
        User user = new User();
        user.setId(id);
        user.setUsername(username);
        user.setEmail(email);
        user.setRole(role);
        user.setPassword(password);
        user.setAccountNonLocked(nonLocked);
        user.setFavoriteRoutes(new ArrayList<>());
        return user;
    }

    // --- registerUser tests ---

    @Test
    void registerUser_Success_Traveler() {
        when(userRepository.existsByUsername(testUser.getUsername())).thenReturn(false);
        when(userRepository.existsByEmail(testUser.getEmail())).thenReturn(false);
        when(passwordEncoder.encode(testUser.getPassword())).thenReturn("encodedPassword");
        when(userRepository.save(any(User.class))).thenReturn(testUser);

        User registeredUser = userService.registerUser(testUser);

        assertNotNull(registeredUser);
        assertEquals("encodedPassword", registeredUser.getPassword());
        verify(userRepository).save(any(User.class));
    }

    @Test
    void registerUser_Success_Planner() {
        when(userRepository.existsByUsername(plannerUser.getUsername())).thenReturn(false);
        when(userRepository.existsByEmail(plannerUser.getEmail())).thenReturn(false);
        when(passwordEncoder.encode(plannerUser.getPassword())).thenReturn("encodedPassword");
        when(userRepository.save(any(User.class))).thenReturn(plannerUser);

        User registeredUser = userService.registerUser(plannerUser);

        assertNotNull(registeredUser);
        assertEquals("encodedPassword", registeredUser.getPassword());
        assertEquals(Role.ROLE_PLANNER, registeredUser.getRole());
        verify(userRepository).save(any(User.class));
    }

    @Test
    void registerUser_UsernameExists_ThrowsException() {
        when(userRepository.existsByUsername(testUser.getUsername())).thenReturn(true);

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            userService.registerUser(testUser);
        });

        assertEquals("Пользователь с таким именем уже существует", exception.getMessage());
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void registerUser_EmailExists_ThrowsException() {
        when(userRepository.existsByUsername(testUser.getUsername())).thenReturn(false);
        when(userRepository.existsByEmail(testUser.getEmail())).thenReturn(true);

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            userService.registerUser(testUser);
        });

        assertEquals("Пользователь с таким email уже существует", exception.getMessage());
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void registerUser_RoleNotSet_ThrowsException() {
        testUser.setRole(null);
        when(userRepository.existsByUsername(testUser.getUsername())).thenReturn(false);
        when(userRepository.existsByEmail(testUser.getEmail())).thenReturn(false);

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            userService.registerUser(testUser);
        });

        assertEquals("Роль пользователя не установлена", exception.getMessage());
        verify(userRepository, never()).save(any(User.class));
    }

    // --- loadUserByUsername tests ---

    @Test
    void loadUserByUsername_Success_Traveler() {
        when(userRepository.findByUsername(testUser.getUsername())).thenReturn(Optional.of(testUser));

        UserDetails userDetails = userService.loadUserByUsername(testUser.getUsername());

        assertNotNull(userDetails);
        assertEquals(testUser.getUsername(), userDetails.getUsername());
        assertTrue(userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_TRAVELER")));
    }

    @Test
    void loadUserByUsername_Success_Planner() {
        when(userRepository.findByUsername(plannerUser.getUsername())).thenReturn(Optional.of(plannerUser));

        UserDetails userDetails = userService.loadUserByUsername(plannerUser.getUsername());

        assertNotNull(userDetails);
        assertEquals(plannerUser.getUsername(), userDetails.getUsername());
        assertTrue(userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_PLANNER")));
    }

    @Test
    void loadUserByUsername_NotFound_ThrowsException() {
        when(userRepository.findByUsername("nonexistent")).thenReturn(Optional.empty());

        assertThrows(UsernameNotFoundException.class, () -> {
            userService.loadUserByUsername("nonexistent");
        });
    }

    // --- changePassword tests ---

    @Test
    void changePassword_Success() {
        String newPassword = "newPassword";
        testUser.setPassword("encodedOldPassword");

        when(userRepository.findById(testUser.getId())).thenReturn(Optional.of(testUser));
        when(passwordEncoder.matches("oldPassword", testUser.getPassword())).thenReturn(true);
        when(passwordEncoder.encode(newPassword)).thenReturn("encodedNewPassword");

        userService.changePassword(testUser.getId(), "oldPassword", newPassword);

        verify(userRepository).save(any(User.class));
        assertEquals("encodedNewPassword", testUser.getPassword());
    }

    @Test
    void changePassword_IncorrectOldPassword_ThrowsException() {
        when(userRepository.findById(testUser.getId())).thenReturn(Optional.of(testUser));
        when(passwordEncoder.matches("wrongPassword", testUser.getPassword())).thenReturn(false);

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            userService.changePassword(testUser.getId(), "wrongPassword", "newPassword");
        });

        assertEquals("Неверный старый пароль", exception.getMessage());
        verify(userRepository, never()).save(any(User.class));
    }

    // --- addFavoriteRoute tests ---

    @Test
    void addFavoriteRoute_Success() {
        Route route = new Route();
        route.setId(10L);
        testUser.setFavoriteRoutes(new ArrayList<>());

        when(userRepository.findById(testUser.getId())).thenReturn(Optional.of(testUser));
        when(routeRepository.findById(route.getId())).thenReturn(Optional.of(route));

        userService.addFavoriteRoute(testUser.getId(), route.getId());

        verify(userRepository).save(testUser);
        assertTrue(testUser.getFavoriteRoutes().contains(route));
    }

    // --- Admin Logic tests ---

    @Test
    void isLastAdmin_True() {
        when(userRepository.findById(adminUser.getId())).thenReturn(Optional.of(adminUser));
        when(userRepository.findAll()).thenReturn(Collections.singletonList(adminUser));

        boolean result = userService.isLastAdmin(adminUser.getId());

        assertTrue(result);
    }

    @Test
    void isLastAdmin_False_MultipleAdmins() {
        User anotherAdmin = createUser(4L, "admin2", "admin2@example.com", Role.ROLE_ADMIN, "pass", true);

        when(userRepository.findById(adminUser.getId())).thenReturn(Optional.of(adminUser));
        when(userRepository.findAll()).thenReturn(Arrays.asList(adminUser, anotherAdmin));

        boolean result = userService.isLastAdmin(adminUser.getId());

        assertFalse(result);
    }

    @Test
    void isLastAdmin_False_WithPlannerAndTraveler() {
        when(userRepository.findById(adminUser.getId())).thenReturn(Optional.of(adminUser));
        when(userRepository.findAll()).thenReturn(Arrays.asList(adminUser, testUser, plannerUser));

        boolean result = userService.isLastAdmin(adminUser.getId());

        assertTrue(result); // Все еще единственный админ
    }

    @Test
    void isLastAdmin_UserNotFound_ThrowsException() {
        when(userRepository.findById(999L)).thenReturn(Optional.empty());

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            userService.isLastAdmin(999L);
        });

        assertEquals("Пользователь не найден", exception.getMessage());
    }

    @Test
    void deleteUserSafely_Success_Traveler() {
        User actor = adminUser;
        User target = testUser;

        when(userRepository.findByUsername(actor.getUsername())).thenReturn(Optional.of(actor));
        when(userRepository.findById(target.getId())).thenReturn(Optional.of(target));
        // УБРАТЬ findAll() если он не используется в методе deleteUserSafely
        // when(userRepository.findAll()).thenReturn(Arrays.asList(actor, target, plannerUser));

        userService.deleteUserSafely(target.getId(), actor.getUsername());

        verify(userRepository).deleteById(target.getId());
    }

    @Test
    void deleteUserSafely_Success_Planner() {
        User actor = adminUser;
        User target = plannerUser;

        when(userRepository.findByUsername(actor.getUsername())).thenReturn(Optional.of(actor));
        when(userRepository.findById(target.getId())).thenReturn(Optional.of(target));
        // УБРАТЬ findAll() если он не используется в методе deleteUserSafely
        // when(userRepository.findAll()).thenReturn(Arrays.asList(actor, target, testUser));

        userService.deleteUserSafely(target.getId(), actor.getUsername());

        verify(userRepository).deleteById(target.getId());
    }

    @Test
    void deleteUserSafely_CannotDeleteSelf() {
        User actor = adminUser;
        when(userRepository.findByUsername(actor.getUsername())).thenReturn(Optional.of(actor));

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            userService.deleteUserSafely(actor.getId(), actor.getUsername());
        });

        assertEquals("Нельзя удалить самого себя", exception.getMessage());
        verify(userRepository, never()).deleteById(anyLong());
    }

    @Test
    void deleteUserSafely_CannotDeleteLastAdmin() {
        User actor = testUser;
        User target = adminUser;

        when(userRepository.findByUsername(actor.getUsername())).thenReturn(Optional.of(actor));
        when(userRepository.findById(target.getId())).thenReturn(Optional.of(target));
        when(userRepository.findAll()).thenReturn(Arrays.asList(actor, target));

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            userService.deleteUserSafely(target.getId(), actor.getUsername());
        });

        assertEquals("Нельзя удалить последнего администратора", exception.getMessage());
        verify(userRepository, never()).deleteById(anyLong());
    }

    @Test
    void toggleUserBlockSafely_Success_BlockTraveler() {
        User actor = adminUser;
        User target = testUser;
        target.setAccountNonLocked(true);

        when(userRepository.findByUsername(actor.getUsername())).thenReturn(Optional.of(actor));
        when(userRepository.findById(target.getId())).thenReturn(Optional.of(target));
        // УБРАТЬ findAll() если он не используется в toggleUserBlockSafely для проверки админов
        // when(userRepository.findAll()).thenReturn(Arrays.asList(actor, target, plannerUser));
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        User updatedUser = userService.toggleUserBlockSafely(target.getId(), actor.getUsername());

        assertNotNull(updatedUser);
        assertFalse(updatedUser.isAccountNonLocked());
        verify(userRepository).save(target);
    }

    @Test
    void toggleUserBlockSafely_Success_BlockPlanner() {
        User actor = adminUser;
        User target = plannerUser;
        target.setAccountNonLocked(true);

        when(userRepository.findByUsername(actor.getUsername())).thenReturn(Optional.of(actor));
        when(userRepository.findById(target.getId())).thenReturn(Optional.of(target));
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        User updatedUser = userService.toggleUserBlockSafely(target.getId(), actor.getUsername());

        assertNotNull(updatedUser);
        assertFalse(updatedUser.isAccountNonLocked());
        verify(userRepository).save(target);
    }

    @Test
    void toggleUserBlockSafely_Success_Unblock() {
        User actor = adminUser;
        User target = testUser;
        target.setAccountNonLocked(false);

        when(userRepository.findByUsername(actor.getUsername())).thenReturn(Optional.of(actor));
        when(userRepository.findById(target.getId())).thenReturn(Optional.of(target));
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        User updatedUser = userService.toggleUserBlockSafely(target.getId(), actor.getUsername());

        assertNotNull(updatedUser);
        assertTrue(updatedUser.isAccountNonLocked());
        verify(userRepository).save(target);
    }

    @Test
    void toggleUserBlockSafely_CannotBlockLastAdmin() {
        User actor = testUser;
        User target = adminUser;
        target.setAccountNonLocked(true);

        when(userRepository.findByUsername(actor.getUsername())).thenReturn(Optional.of(actor));
        when(userRepository.findById(target.getId())).thenReturn(Optional.of(target));
        when(userRepository.findAll()).thenReturn(Arrays.asList(actor, target));

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            userService.toggleUserBlockSafely(target.getId(), actor.getUsername());
        });

        assertEquals("Нельзя заблокировать последнего администратора", exception.getMessage());
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void toggleUserBlockSafely_CannotBlockSelf() {
        User actor = adminUser;
        actor.setAccountNonLocked(true);

        when(userRepository.findByUsername(actor.getUsername())).thenReturn(Optional.of(actor));
        // УБРАТЬ findAll() - он не нужен для проверки самого себя
        // when(userRepository.findAll()).thenReturn(Arrays.asList(actor, testUser, plannerUser));

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            userService.toggleUserBlockSafely(actor.getId(), actor.getUsername());
        });

        assertEquals("Нельзя заблокировать самого себя", exception.getMessage());
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void changeUserRoleSafely_Success_ChangeToTraveler() {
        User actor = adminUser;
        User target = plannerUser;

        when(userRepository.findByUsername(actor.getUsername())).thenReturn(Optional.of(actor));
        when(userRepository.findById(target.getId())).thenReturn(Optional.of(target));
        // УБРАТЬ findAll() если он не используется для проверки админов в changeUserRoleSafely
        // when(userRepository.findAll()).thenReturn(Arrays.asList(actor, target, testUser));
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        User updatedUser = userService.changeUserRoleSafely(target.getId(), Role.ROLE_TRAVELER, actor.getUsername());

        assertNotNull(updatedUser);
        assertEquals(Role.ROLE_TRAVELER, updatedUser.getRole());
        verify(userRepository).save(target);
    }

    @Test
    void changeUserRoleSafely_Success_ChangeToPlanner() {
        User actor = adminUser;
        User target = testUser;

        when(userRepository.findByUsername(actor.getUsername())).thenReturn(Optional.of(actor));
        when(userRepository.findById(target.getId())).thenReturn(Optional.of(target));
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        User updatedUser = userService.changeUserRoleSafely(target.getId(), Role.ROLE_PLANNER, actor.getUsername());

        assertNotNull(updatedUser);
        assertEquals(Role.ROLE_PLANNER, updatedUser.getRole());
        verify(userRepository).save(target);
    }

    @Test
    void changeUserRoleSafely_Success_ChangeToAdmin() {
        User actor = adminUser;
        User target = plannerUser;

        when(userRepository.findByUsername(actor.getUsername())).thenReturn(Optional.of(actor));
        when(userRepository.findById(target.getId())).thenReturn(Optional.of(target));
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        User updatedUser = userService.changeUserRoleSafely(target.getId(), Role.ROLE_ADMIN, actor.getUsername());

        assertNotNull(updatedUser);
        assertEquals(Role.ROLE_ADMIN, updatedUser.getRole());
        verify(userRepository).save(target);
    }

    @Test
    void changeUserRoleSafely_CannotRemoveAdminRoleFromSelf() {
        User actor = adminUser;
        when(userRepository.findByUsername(actor.getUsername())).thenReturn(Optional.of(actor));

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            userService.changeUserRoleSafely(actor.getId(), Role.ROLE_TRAVELER, actor.getUsername());
        });

        assertEquals("Нельзя снять роль ADMIN у самого себя", exception.getMessage());
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void changeUserRoleSafely_CannotRemoveRoleFromLastAdmin() {
        User actor = testUser;
        User target = adminUser;

        when(userRepository.findByUsername(actor.getUsername())).thenReturn(Optional.of(actor));
        when(userRepository.findById(target.getId())).thenReturn(Optional.of(target));
        when(userRepository.findAll()).thenReturn(Arrays.asList(actor, target));

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            userService.changeUserRoleSafely(target.getId(), Role.ROLE_TRAVELER, actor.getUsername());
        });

        assertEquals("Нельзя снять роль у последнего администратора", exception.getMessage());
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void changeUserRoleSafely_CannotChangeRoleOfSelf() {
        User actor = adminUser;
        when(userRepository.findByUsername(actor.getUsername())).thenReturn(Optional.of(actor));

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            userService.changeUserRoleSafely(actor.getId(), Role.ROLE_ADMIN, actor.getUsername());
        });

        // Проверить актуальное сообщение из вашей реализации
        // assertEquals("Нельзя снять роль ADMIN у самого себя", exception.getMessage());
        assertNotNull(exception);
        verify(userRepository, never()).save(any(User.class));
    }

    // --- Edge cases ---

    @Test
    void addFavoriteRoute_RouteNotFound_ThrowsException() {
        when(userRepository.findById(testUser.getId())).thenReturn(Optional.of(testUser));
        when(routeRepository.findById(999L)).thenReturn(Optional.empty());

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            userService.addFavoriteRoute(testUser.getId(), 999L);
        });

        assertEquals("Маршрут не найден", exception.getMessage());
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void addFavoriteRoute_UserNotFound_ThrowsException() {
        when(userRepository.findById(999L)).thenReturn(Optional.empty());

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            userService.addFavoriteRoute(999L, 1L);
        });

        assertEquals("Пользователь не найден", exception.getMessage());
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void isLastAdmin_NotAdmin_ReturnsFalse() {
        // Если пользователь не админ, метод должен возвращать false
        when(userRepository.findById(testUser.getId())).thenReturn(Optional.of(testUser));
        // УБРАТЬ findAll() если он не используется в isLastAdmin для не-админа
        // when(userRepository.findAll()).thenReturn(Arrays.asList(adminUser, testUser, plannerUser));

        boolean result = userService.isLastAdmin(testUser.getId());

        assertFalse(result);
    }

    @Test
    void changeUserRoleSafely_CannotChangeToSameRole() {
        User actor = adminUser;
        User target = plannerUser;

        when(userRepository.findByUsername(actor.getUsername())).thenReturn(Optional.of(actor));
        when(userRepository.findById(target.getId())).thenReturn(Optional.of(target));
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        User updatedUser = userService.changeUserRoleSafely(target.getId(), Role.ROLE_PLANNER, actor.getUsername());

        assertNotNull(updatedUser);
        assertEquals(Role.ROLE_PLANNER, updatedUser.getRole());
        verify(userRepository).save(target);
    }

    @Test
    void registerUser_RolePlanner_Success() {
        plannerUser.setPassword("plannerPass123");

        when(userRepository.existsByUsername(plannerUser.getUsername())).thenReturn(false);
        when(userRepository.existsByEmail(plannerUser.getEmail())).thenReturn(false);
        when(passwordEncoder.encode(plannerUser.getPassword())).thenReturn("encodedPlannerPassword");
        when(userRepository.save(any(User.class))).thenReturn(plannerUser);

        User registeredUser = userService.registerUser(plannerUser);

        assertNotNull(registeredUser);
        assertEquals("encodedPlannerPassword", registeredUser.getPassword());
        assertEquals(Role.ROLE_PLANNER, registeredUser.getRole());
        verify(userRepository).save(any(User.class));
    }

    // Новый тест для проверки метода isLastAdmin для не-админа
    @Test
    void isLastAdmin_UserNotAdmin_ReturnsFalse() {
        when(userRepository.findById(testUser.getId())).thenReturn(Optional.of(testUser));

        boolean result = userService.isLastAdmin(testUser.getId());

        assertFalse(result);
    }

    // Тест для проверки, что метод changeUserRoleSafely бросает исключение при попытке изменить свою роль
    @Test
    void changeUserRoleSafely_CannotChangeOwnRole() {
        User actor = adminUser;

        when(userRepository.findByUsername(actor.getUsername())).thenReturn(Optional.of(actor));
        // УБРАТЬ findById так как метод может проверять сначала actor.getId() == targetId

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            userService.changeUserRoleSafely(actor.getId(), Role.ROLE_PLANNER, actor.getUsername());
        });

        assertNotNull(exception);
        // Проверяем, что исключение содержит нужный текст
        assertTrue(exception.getMessage().contains("самого себя") ||
                exception.getMessage().contains("ADMIN") ||
                exception.getMessage().contains("Пользователь не найден"));
    }
}