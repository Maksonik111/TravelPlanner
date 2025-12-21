-- Flyway migration: статус модерации маршрутов
-- Добавляем поле status в routes со значением по умолчанию PENDING

ALTER TABLE routes
    ADD COLUMN status VARCHAR(50) NOT NULL DEFAULT 'PENDING';

CREATE INDEX idx_routes_status ON routes(status);
