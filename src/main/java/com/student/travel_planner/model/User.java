package com.student.travel_planner.model;

import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
        name = "users",
        indexes = {
                @Index(name = "idx_users_role", columnList = "role")
        }
)
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String username;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String password;

    @Column(nullable = false)
    private String fullName;

    @Column(nullable = false)
    private boolean accountNonLocked = true;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role = Role.ROLE_TRAVELER;

    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Booking> bookings = new ArrayList<>();

    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Review> reviews = new ArrayList<>();

    @ManyToMany
    @JoinTable(
            name = "user_favorite_routes",
            joinColumns = @JoinColumn(name = "user_id"),
            inverseJoinColumns = @JoinColumn(name = "route_id")
    )
    private List<Route> favoriteRoutes = new ArrayList<>();

    @OneToMany(mappedBy = "createdBy", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Route> createdRoutes = new ArrayList<>();

    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Plan> plans = new ArrayList<>();

    // Конструкторы
    public User() {
    }

    public User(String username, String email, String password, String fullName) {
        this.username = username;
        this.email = email;
        this.password = password;
        this.fullName = fullName;
    }

    public User(String username, String email, String password, String fullName, Role role) {
        this.username = username;
        this.email = email;
        this.password = password;
        this.fullName = fullName;
        this.role = role;
    }

    // Геттеры
    public Long getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getEmail() {
        return email;
    }

    public String getPassword() {
        return password;
    }

    public String getFullName() {
        return fullName;
    }

    public boolean isAccountNonLocked() {
        return accountNonLocked;
    }

    public Role getRole() {
        return role;
    }

    public List<Booking> getBookings() {
        return bookings;
    }

    public List<Review> getReviews() {
        return reviews;
    }

    public List<Route> getCreatedRoutes() {
        return createdRoutes;
    }

    public List<Route> getFavoriteRoutes() {
        return favoriteRoutes;
    }

    public List<Plan> getPlans() {
        return plans;
    }

    // Сеттеры
    public void setId(Long id) {
        this.id = id;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public void setAccountNonLocked(boolean accountNonLocked) {
        this.accountNonLocked = accountNonLocked;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public void setBookings(List<Booking> bookings) {
        this.bookings = bookings;
    }

    public void setReviews(List<Review> reviews) {
        this.reviews = reviews;
    }

    public void setFavoriteRoutes(List<Route> favoriteRoutes) {
        this.favoriteRoutes = favoriteRoutes;
    }

    public void setCreatedRoutes(List<Route> createdRoutes) {
        this.createdRoutes = createdRoutes;
    }

    public void setPlans(List<Plan> plans) {
        this.plans = plans;
    }

    // Методы для управления связями
    public void addBooking(Booking booking) {
        if (booking != null) {
            bookings.add(booking);
            booking.setUser(this);
        }
    }

    public void addReview(Review review) {
        if (review != null) {
            reviews.add(review);
            review.setUser(this);
        }
    }

    public void addFavoriteRoute(Route route) {
        if (route != null && !favoriteRoutes.contains(route)) {
            favoriteRoutes.add(route);
        }
    }

    public void removeFavoriteRoute(Route route) {
        if (route != null) {
            favoriteRoutes.remove(route);
        }
    }

    public void addCreatedRoute(Route route) {
        if (route != null) {
            createdRoutes.add(route);
            route.setCreatedBy(this);
        }
    }

    public void addPlan(Plan plan) {
        if (plan != null) {
            plans.add(plan);
            plan.setUser(this);
        }
    }

    @Override
    public String toString() {
        return "User{" +
                "id=" + id +
                ", username='" + username + '\'' +
                ", email='" + email + '\'' +
                ", fullName='" + fullName + '\'' +
                ", role=" + role +
                ", accountNonLocked=" + accountNonLocked +
                '}';
    }
}
