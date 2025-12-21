-- Flyway migration: базовая схема для Travel Planner
-- Таблицы: users, routes, bookings, reviews
-- MySQL, UTF8MB4

CREATE TABLE IF NOT EXISTS users (
    id BIGINT NOT NULL AUTO_INCREMENT,
    username VARCHAR(255) NOT NULL,
    email VARCHAR(255) NOT NULL,
    password VARCHAR(255) NOT NULL,
    full_name VARCHAR(255) NOT NULL,
    account_non_locked BIT(1) NOT NULL DEFAULT b'1',
    role VARCHAR(50) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_users_username UNIQUE (username),
    CONSTRAINT uq_users_email UNIQUE (email),
    INDEX idx_users_role (role)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS routes (
    id BIGINT NOT NULL AUTO_INCREMENT,
    title VARCHAR(100) NOT NULL,
    description TEXT NULL,
    location VARCHAR(100) NOT NULL,
    coordinates VARCHAR(50) NULL,
    price DOUBLE NULL,
    duration_days INT NULL,
    created_by BIGINT NOT NULL,
    PRIMARY KEY (id),
    INDEX idx_routes_location (location),
    INDEX idx_routes_created_by (created_by),
    INDEX idx_routes_title (title),
    CONSTRAINT fk_routes_created_by_user
        FOREIGN KEY (created_by) REFERENCES users (id)
        ON DELETE RESTRICT
        ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS bookings (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    route_id BIGINT NOT NULL,
    status VARCHAR(50) NOT NULL,
    booked_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    -- один активный факт бронирования маршрута пользователем (логика сервиса тоже на это опирается)
    CONSTRAINT uq_bookings_user_route UNIQUE (user_id, route_id),
    INDEX idx_bookings_user (user_id),
    INDEX idx_bookings_route (route_id),
    INDEX idx_bookings_status (status),
    INDEX idx_bookings_booked_at (booked_at),
    CONSTRAINT fk_bookings_user
        FOREIGN KEY (user_id) REFERENCES users (id)
        ON DELETE CASCADE
        ON UPDATE CASCADE,
    CONSTRAINT fk_bookings_route
        FOREIGN KEY (route_id) REFERENCES routes (id)
        ON DELETE CASCADE
        ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS reviews (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    route_id BIGINT NOT NULL,
    rating INT NOT NULL,
    comment TEXT NULL,
    status VARCHAR(50) NOT NULL,
    created_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    -- один отзыв на маршрут от пользователя (как в ReviewService)
    CONSTRAINT uq_reviews_user_route UNIQUE (user_id, route_id),
    INDEX idx_reviews_route (route_id),
    INDEX idx_reviews_user (user_id),
    INDEX idx_reviews_status (status),
    INDEX idx_reviews_created_at (created_at),
    INDEX idx_reviews_rating (rating),
    CONSTRAINT chk_reviews_rating CHECK (rating BETWEEN 1 AND 5),
    CONSTRAINT fk_reviews_user
        FOREIGN KEY (user_id) REFERENCES users (id)
        ON DELETE CASCADE
        ON UPDATE CASCADE,
    CONSTRAINT fk_reviews_route
        FOREIGN KEY (route_id) REFERENCES routes (id)
        ON DELETE CASCADE
        ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Любимые маршруты пользователя
CREATE TABLE IF NOT EXISTS user_favorite_routes (
    user_id BIGINT NOT NULL,
    route_id BIGINT NOT NULL,
    PRIMARY KEY (user_id, route_id),
    INDEX idx_ufr_route (route_id),
    CONSTRAINT fk_ufr_user
        FOREIGN KEY (user_id) REFERENCES users (id)
        ON DELETE CASCADE
        ON UPDATE CASCADE,
    CONSTRAINT fk_ufr_route
        FOREIGN KEY (route_id) REFERENCES routes (id)
        ON DELETE CASCADE
        ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Планы путешествий
CREATE TABLE IF NOT EXISTS plans (
    id BIGINT NOT NULL AUTO_INCREMENT,
    route_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    date_start DATE NOT NULL,
    date_end DATE NOT NULL,
    details TEXT NULL,
    PRIMARY KEY (id),
    INDEX idx_plans_route (route_id),
    INDEX idx_plans_user (user_id),
    INDEX idx_plans_date_start (date_start),
    INDEX idx_plans_date_end (date_end),
    CONSTRAINT fk_plans_route
        FOREIGN KEY (route_id) REFERENCES routes (id)
        ON DELETE CASCADE
        ON UPDATE CASCADE,
    CONSTRAINT fk_plans_user
        FOREIGN KEY (user_id) REFERENCES users (id)
        ON DELETE CASCADE
        ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
