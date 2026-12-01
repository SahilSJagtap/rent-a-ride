-- RentARide schema (MySQL 8.0.16+ because of CHECK constraints)
-- Run ONCE against an EMPTY database. It contains no DROP statements.

CREATE DATABASE IF NOT EXISTS rentaride_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE rentaride_db;

CREATE TABLE users (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    full_name     VARCHAR(100) NOT NULL,
    email         VARCHAR(150) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    phone         VARCHAR(20)  NULL,
    status        VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE',
    created_at    DATETIME     NOT NULL,
    updated_at    DATETIME     NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_user_email UNIQUE (email),
    CONSTRAINT chk_user_status CHECK (status IN ('ACTIVE','INACTIVE','SUSPENDED'))
) ENGINE=InnoDB;

CREATE TABLE roles (
    id   BIGINT      NOT NULL AUTO_INCREMENT,
    name VARCHAR(30) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_role_name UNIQUE (name),
    CONSTRAINT chk_role_name CHECK (name IN ('CUSTOMER','VENDOR','ADMIN'))
) ENGINE=InnoDB;

CREATE TABLE user_roles (
    user_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,
    PRIMARY KEY (user_id, role_id),
    CONSTRAINT fk_user_roles_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_user_roles_role FOREIGN KEY (role_id) REFERENCES roles (id)
) ENGINE=InnoDB;

CREATE TABLE customers (
    id      BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_customer_user UNIQUE (user_id),
    CONSTRAINT fk_customer_user FOREIGN KEY (user_id) REFERENCES users (id)
) ENGINE=InnoDB;

CREATE TABLE vendors (
    id              BIGINT       NOT NULL AUTO_INCREMENT,
    user_id         BIGINT       NOT NULL,
    business_name   VARCHAR(150) NOT NULL,
    approval_status VARCHAR(20)  NOT NULL DEFAULT 'PENDING',
    reviewed_by     BIGINT       NULL,
    reviewed_at     DATETIME     NULL,
    created_at      DATETIME     NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_vendor_user UNIQUE (user_id),
    CONSTRAINT fk_vendor_user     FOREIGN KEY (user_id)     REFERENCES users (id),
    CONSTRAINT fk_vendor_reviewer FOREIGN KEY (reviewed_by) REFERENCES users (id),
    CONSTRAINT chk_vendor_status CHECK (approval_status IN ('PENDING','APPROVED','REJECTED')),
    INDEX idx_vendor_approval_created (approval_status, created_at)
) ENGINE=InnoDB;

CREATE TABLE cities (
    id        BIGINT       NOT NULL AUTO_INCREMENT,
    name      VARCHAR(100) NOT NULL,
    state     VARCHAR(100) NOT NULL,
    country   VARCHAR(100) NOT NULL,
    is_active TINYINT(1)   NOT NULL DEFAULT 1,
    PRIMARY KEY (id),
    CONSTRAINT uk_city UNIQUE (name, state, country)
) ENGINE=InnoDB;

CREATE TABLE pickup_points (
    id        BIGINT       NOT NULL AUTO_INCREMENT,
    city_id   BIGINT       NOT NULL,
    name      VARCHAR(150) NOT NULL,
    address   VARCHAR(255) NOT NULL,
    is_active TINYINT(1)   NOT NULL DEFAULT 1,
    PRIMARY KEY (id),
    CONSTRAINT fk_pickup_city FOREIGN KEY (city_id) REFERENCES cities (id)
) ENGINE=InnoDB;

CREATE TABLE vehicles (
    id                  BIGINT         NOT NULL AUTO_INCREMENT,
    vendor_id           BIGINT         NOT NULL,
    pickup_point_id     BIGINT         NOT NULL,
    registration_number VARCHAR(30)    NOT NULL,
    brand               VARCHAR(80)    NOT NULL,
    model               VARCHAR(100)   NOT NULL,
    category            VARCHAR(10)    NOT NULL,
    daily_rate          DECIMAL(10,2)  NOT NULL,
    status              VARCHAR(20)    NOT NULL DEFAULT 'ACTIVE',
    image_url           VARCHAR(500)   NULL,
    description         VARCHAR(1000)  NULL,
    created_at          DATETIME       NOT NULL,
    updated_at          DATETIME       NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_vehicle_registration UNIQUE (registration_number),
    CONSTRAINT fk_vehicle_vendor FOREIGN KEY (vendor_id)       REFERENCES vendors (id),
    CONSTRAINT fk_vehicle_pickup FOREIGN KEY (pickup_point_id) REFERENCES pickup_points (id),
    CONSTRAINT chk_vehicle_category CHECK (category IN ('BIKE','CAR')),
    CONSTRAINT chk_vehicle_status   CHECK (status IN ('ACTIVE','DRAFT','INACTIVE','SUSPENDED')),
    CONSTRAINT chk_vehicle_rate     CHECK (daily_rate > 0),
    INDEX idx_vehicle_status_category_pickup (status, category, pickup_point_id),
    INDEX idx_vehicle_vendor_status (vendor_id, status)
) ENGINE=InnoDB;

CREATE TABLE bookings (
    id                  BIGINT        NOT NULL AUTO_INCREMENT,
    booking_reference   VARCHAR(40)   NOT NULL,
    customer_id         BIGINT        NOT NULL,
    vehicle_id          BIGINT        NOT NULL,
    pickup_point_id     BIGINT        NOT NULL,
    pickup_at           DATETIME      NOT NULL,
    return_date         DATE          NOT NULL,
    billable_days       INTEGER       NOT NULL,
    daily_rate_snapshot DECIMAL(10,2) NOT NULL,
    total_amount        DECIMAL(12,2) NOT NULL,
    status              VARCHAR(20)   NOT NULL,
    cancelled_at        DATETIME      NULL,
    created_at          DATETIME      NOT NULL,
    updated_at          DATETIME      NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_booking_reference UNIQUE (booking_reference),
    CONSTRAINT fk_booking_customer FOREIGN KEY (customer_id)     REFERENCES customers (id),
    CONSTRAINT fk_booking_vehicle  FOREIGN KEY (vehicle_id)      REFERENCES vehicles (id),
    CONSTRAINT fk_booking_pickup   FOREIGN KEY (pickup_point_id) REFERENCES pickup_points (id),
    CONSTRAINT chk_booking_status CHECK (status IN ('PENDING_PAYMENT','CONFIRMED','PAYMENT_FAILED','CANCELLED','COMPLETED')),
    CONSTRAINT chk_booking_days   CHECK (billable_days >= 1),
    CONSTRAINT chk_booking_pickup_time CHECK (TIME(pickup_at) = '10:00:00'),
    CONSTRAINT chk_booking_days_match  CHECK (billable_days = DATEDIFF(return_date, DATE(pickup_at))),
    CONSTRAINT chk_booking_total  CHECK (total_amount = daily_rate_snapshot * billable_days),
    INDEX idx_booking_vehicle_status (vehicle_id, status),
    INDEX idx_booking_customer_created (customer_id, created_at),
    INDEX idx_booking_pickup_time (pickup_point_id, pickup_at)
) ENGINE=InnoDB;

CREATE TABLE payments (
    id                BIGINT        NOT NULL AUTO_INCREMENT,
    booking_id        BIGINT        NOT NULL,
    payment_reference VARCHAR(40)   NOT NULL,
    amount            DECIMAL(12,2) NOT NULL,
    method            VARCHAR(20)   NOT NULL,
    attempt_number    INTEGER       NOT NULL,
    status            VARCHAR(20)   NOT NULL,
    created_at        DATETIME      NOT NULL,
    updated_at        DATETIME      NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_payment_reference UNIQUE (payment_reference),
    CONSTRAINT uk_payment_booking_attempt UNIQUE (booking_id, attempt_number),
    CONSTRAINT fk_payment_booking FOREIGN KEY (booking_id) REFERENCES bookings (id),
    CONSTRAINT chk_payment_status  CHECK (status IN ('PENDING','SUCCESS','FAILED')),
    CONSTRAINT chk_payment_method  CHECK (method IN ('UPI','CARD','NET_BANKING','WALLET')),
    CONSTRAINT chk_payment_attempt CHECK (attempt_number >= 1),
    CONSTRAINT chk_payment_amount  CHECK (amount > 0),
    INDEX idx_payment_booking_created (booking_id, created_at)
) ENGINE=InnoDB;

CREATE TABLE reviews (
    id          BIGINT        NOT NULL AUTO_INCREMENT,
    booking_id  BIGINT        NOT NULL,
    customer_id BIGINT        NOT NULL,
    rating      INTEGER       NOT NULL,
    comment     VARCHAR(1000) NULL,
    created_at  DATETIME      NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_review_booking UNIQUE (booking_id),
    CONSTRAINT fk_review_booking  FOREIGN KEY (booking_id)  REFERENCES bookings (id),
    CONSTRAINT fk_review_customer FOREIGN KEY (customer_id) REFERENCES customers (id),
    CONSTRAINT chk_review_rating CHECK (rating >= 1 AND rating <= 5)
) ENGINE=InnoDB;

-- Seed reference data (the application also seeds these idempotently at startup)
INSERT INTO roles (name) VALUES ('CUSTOMER'), ('VENDOR'), ('ADMIN');
