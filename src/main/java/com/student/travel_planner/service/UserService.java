package com.student.travel_planner.service;

import com.student.travel_planner.model.User;
import com.student.travel_planner.model.Role;
import com.student.travel_planner.model.Route;
import com.student.travel_planner.repository.RouteRepository;
import com.student.travel_planner.repository.UserRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

import java.util.Objects;

@Service
@Transactional
public class UserService implements UserDetailsService {

    private final UserRepository userRepository;
    private final RouteRepository routeRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, RouteRepository routeRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.routeRepository = routeRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // Регистрация нового пользователя
    public User registerUser(User user) {
        if (userRepository.existsByUsername(user.getUsername())) {
            throw new RuntimeException("Пользователь с таким именем уже существует");
        }
        if (userRepository.existsByEmail(user.getEmail())) {
            throw new RuntimeException("Пользователь с таким email уже существует");
        }

        user.setPassword(passwordEncoder.encode(user.getPassword()));

        // Роль должна быть установлена в контроллере AuthController
        if (user.getRole() == null) {
            throw new RuntimeException("Роль пользователя не установлена");
        }

        return userRepository.save(user);
    }

    // Аутентификация пользователя (для Spring Security)
    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("Пользователь не найден: " + username));

        return org.springframework.security.core.userdetails.User
                .withUsername(user.getUsername())
                .password(user.getPassword())
                .accountLocked(!user.isAccountNonLocked())
                .roles(user.getRole().name().replace("ROLE_", ""))
                .build();
    }

    // Получить всех пользователей
    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    // Найти пользователя по ID
    public Optional<User> getUserById(Long id) {
        return userRepository.findById(id);
    }

    // Найти пользователя по имени
    public Optional<User> findByUsername(String username) {
        return userRepository.findByUsername(username);
    }

    // Найти пользователя по email
    public Optional<User> findByEmail(String email) {
        return userRepository.findByEmail(email);
    }

    // Обновить пользователя
    public User updateUser(User user) {
        return userRepository.save(user);
    }

    // Добавить маршрут в избранное
    @Transactional
    public void addFavoriteRoute(Long userId, Long routeId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("Пользователь не найден"));
        Route route = routeRepository.findById(routeId)
                .orElseThrow(() -> new RuntimeException("Маршрут не найден"));

        user.addFavoriteRoute(route);
        userRepository.save(user);
    }

    // Удалить маршрут из избранного
    @Transactional
    public void removeFavoriteRoute(Long userId, Long routeId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("Пользователь не найден"));
        Route route = routeRepository.findById(routeId)
                .orElseThrow(() -> new RuntimeException("Маршрут не найден"));

        user.removeFavoriteRoute(route);
        userRepository.save(user);
    }

    // Изменить пароль пользователя
    public void changePassword(Long userId, String oldPassword, String newPassword) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("Пользователь не найден"));

        if (!passwordEncoder.matches(oldPassword, user.getPassword())) {
            throw new RuntimeException("Неверный старый пароль");
        }

        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);
    }

    public long countAdmins() {
        return userRepository.findAll().stream()
                .filter(u -> u.getRole() == Role.ROLE_ADMIN)
                .count();
    }

    public boolean isLastAdmin(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("Пользователь не найден"));
        return user.getRole() == Role.ROLE_ADMIN && countAdmins() <= 1;
    }

    // Удалить пользователя
    public void deleteUser(Long id) {
        userRepository.deleteById(id);
    }

    public void deleteUserSafely(Long targetUserId, String actorUsername) {
        User actor = userRepository.findByUsername(actorUsername)
                .orElseThrow(() -> new RuntimeException("Пользователь не найден"));

        if (Objects.equals(actor.getId(), targetUserId)) {
            throw new RuntimeException("Нельзя удалить самого себя");
        }
        if (isLastAdmin(targetUserId)) {
            throw new RuntimeException("Нельзя удалить последнего администратора");
        }
        userRepository.deleteById(targetUserId);
    }

    public User toggleUserBlockSafely(Long targetUserId, String actorUsername) {
        User actor = userRepository.findByUsername(actorUsername)
                .orElseThrow(() -> new RuntimeException("Пользователь не найден"));

        if (Objects.equals(actor.getId(), targetUserId)) {
            throw new RuntimeException("Нельзя заблокировать самого себя");
        }

        User target = userRepository.findById(targetUserId)
                .orElseThrow(() -> new RuntimeException("Пользователь не найден"));

        // блокировка последнего админа запрещена
        if (target.getRole() == Role.ROLE_ADMIN && countAdmins() <= 1 && target.isAccountNonLocked()) {
            throw new RuntimeException("Нельзя заблокировать последнего администратора");
        }

        target.setAccountNonLocked(!target.isAccountNonLocked());
        return userRepository.save(target);
    }

    public User changeUserRoleSafely(Long targetUserId, Role newRole, String actorUsername) {
        User actor = userRepository.findByUsername(actorUsername)
                .orElseThrow(() -> new RuntimeException("Пользователь не найден"));

        if (Objects.equals(actor.getId(), targetUserId) && newRole != Role.ROLE_ADMIN) {
            throw new RuntimeException("Нельзя снять роль ADMIN у самого себя");
        }

        User target = userRepository.findById(targetUserId)
                .orElseThrow(() -> new RuntimeException("Пользователь не найден"));

        if (target.getRole() == Role.ROLE_ADMIN && newRole != Role.ROLE_ADMIN && countAdmins() <= 1) {
            throw new RuntimeException("Нельзя снять роль у последнего администратора");
        }

        target.setRole(newRole);
        return userRepository.save(target);
    }

    // Изменить роль пользователя (для админа)
    public User changeUserRole(Long userId, Role newRole) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("Пользователь не найден"));
        user.setRole(newRole);
        return userRepository.save(user);
    }

    // Переключить статус блокировки пользователя (для админа)
    public User toggleUserBlock(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("Пользователь не найден"));
        user.setAccountNonLocked(!user.isAccountNonLocked());
        return userRepository.save(user);
    }

    // Проверить, существует ли пользователь
    public boolean userExists(String username) {
        return userRepository.existsByUsername(username);
    }
}
