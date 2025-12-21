package com.student.travel_planner.model;

import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;

import com.student.travel_planner.model.RouteStatus;

@Entity
@Table(
        name = "routes",
        indexes = {
                @Index(name = "idx_routes_location", columnList = "location"),
                @Index(name = "idx_routes_title", columnList = "title"),
                @Index(name = "idx_routes_created_by", columnList = "created_by")
        }
)
public class Route {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false, length = 100)
    private String location;

    @Column(length = 50)
    private String coordinates;

    @Column
    private Double price = 0.0;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by", nullable = false)
    private User createdBy;

    @OneToMany(mappedBy = "route", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Plan> plans = new ArrayList<>();

    @OneToMany(mappedBy = "route", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Review> reviews = new ArrayList<>();

    @OneToMany(mappedBy = "route", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Booking> bookings = new ArrayList<>();

    @Column
    private Integer durationDays = 1; // Добавляем поле для длительности маршрута

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RouteStatus status = RouteStatus.PENDING;

    // Конструкторы
    public Route() {
    }

    public Route(String title, String description, String location, Double price, User createdBy) {
        this.title = title;
        this.description = description;
        this.location = location;
        this.price = price;
        this.createdBy = createdBy;
    }

    // Геттеры
    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public String getLocation() {
        return location;
    }

    public String getCoordinates() {
        return coordinates;
    }

    public Double getPrice() {
        return price;
    }

    public User getCreatedBy() {
        return createdBy;
    }

    public List<Plan> getPlans() {
        return plans;
    }

    public List<Review> getReviews() {
        return reviews;
    }

    public List<Booking> getBookings() {
        return bookings;
    }

    public RouteStatus getStatus() {
        return status;
    }

    // Сеттеры
    public void setId(Long id) {
        this.id = id;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public void setCoordinates(String coordinates) {
        this.coordinates = coordinates;
    }

    public void setPrice(Double price) {
        this.price = price;
    }

    public void setCreatedBy(User createdBy) {
        this.createdBy = createdBy;
    }

    public void setPlans(List<Plan> plans) {
        this.plans = plans;
    }

    public void setReviews(List<Review> reviews) {
        this.reviews = reviews;
    }

    public void setBookings(List<Booking> bookings) {
        this.bookings = bookings;
    }

    public void setStatus(RouteStatus status) {
        this.status = status;
    }

    // Методы для управления связями
    public void addPlan(Plan plan) {
        if (plan != null) {
            plans.add(plan);
            plan.setRoute(this);
        }
    }

    public void addReview(Review review) {
        if (review != null) {
            reviews.add(review);
            review.setRoute(this);
        }
    }

    // Метод для получения среднего рейтинга
    public Double getAverageRating() {
        if (reviews == null || reviews.isEmpty()) {
            return 0.0;
        }
        double sum = 0.0;
        for (Review review : reviews) {
            sum += review.getRating();
        }
        return Math.round((sum / reviews.size()) * 10.0) / 10.0;
    }

    // Метод для форматирования цены
    public Integer getDurationDays() {
        return durationDays;
    }

    public void setDurationDays(Integer durationDays) {
        this.durationDays = durationDays;
    }

    public String getFormattedPrice() {
        return String.format("%.2f ₽", price != null ? price : 0.0);
    }

    @Override
    public String toString() {
        return "Route{" +
                "id=" + id +
                ", title='" + title + '\'' +
                ", location='" + location + '\'' +
                ", price=" + price +
                '}';
    }
}
