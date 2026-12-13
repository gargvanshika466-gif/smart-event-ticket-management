-- Smart Event Ticket Management System
-- Database Schema

CREATE DATABASE IF NOT EXISTS smart_event_db;
USE smart_event_db;

-- 1. Users Table

CREATE TABLE IF NOT EXISTS users (
                                     user_id VARCHAR(50) NOT NULL,
    name VARCHAR(100) NOT NULL,
    email VARCHAR(150) NOT NULL UNIQUE,
    role ENUM('ADMIN', 'ORGANIZER', 'ATTENDEE') NOT NULL,

    PRIMARY KEY (user_id)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4
    COLLATE=utf8mb4_0900_ai_ci;


-- 2. Venues Table

CREATE TABLE IF NOT EXISTS venues (
    venue_id INT NOT NULL AUTO_INCREMENT,
    name VARCHAR(100) NOT NULL,
    city VARCHAR(100) NOT NULL,
    capacity INT NOT NULL,

    PRIMARY KEY (venue_id),

    CHECK (capacity > 0)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4
    COLLATE=utf8mb4_0900_ai_ci;


-- 3. Events Table

CREATE TABLE IF NOT EXISTS events (
    event_id VARCHAR(50) NOT NULL,
    title VARCHAR(150) NOT NULL,
    venue_id INT NOT NULL,
    event_date DATE NOT NULL,
    status ENUM('ACTIVE', 'CANCELLED', 'COMPLETED')
    NOT NULL DEFAULT 'ACTIVE',

    PRIMARY KEY (event_id),

    FOREIGN KEY (venue_id)
    REFERENCES venues(venue_id)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4
    COLLATE=utf8mb4_0900_ai_ci;


-- 4. Ticket Categories Table

CREATE TABLE IF NOT EXISTS ticket_categories (
                                                 category_id VARCHAR(50) NOT NULL,
    event_id VARCHAR(50) NOT NULL,
    name VARCHAR(100) NOT NULL,
    price DECIMAL(10,2) NOT NULL,
    total_seats INT NOT NULL,
    available_seats INT NOT NULL,

    PRIMARY KEY (event_id, category_id),

    FOREIGN KEY (event_id)
    REFERENCES events(event_id),

    CHECK (price >= 0),
    CHECK (total_seats > 0),
    CHECK (available_seats >= 0),
    CHECK (available_seats <= total_seats)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4
    COLLATE=utf8mb4_0900_ai_ci;


-- 5. Bookings Table

CREATE TABLE IF NOT EXISTS bookings (
                                        booking_id VARCHAR(50) NOT NULL,
    user_id VARCHAR(50) NOT NULL,
    event_id VARCHAR(50) NOT NULL,
    category_id VARCHAR(50) NOT NULL,
    status ENUM('CONFIRMED', 'WAITLISTED', 'CANCELLED')
    NOT NULL,
    ticket_code VARCHAR(100) DEFAULT NULL UNIQUE,
    created_at TIMESTAMP(6) NULL
    DEFAULT CURRENT_TIMESTAMP(6),

    PRIMARY KEY (booking_id),

    FOREIGN KEY (user_id)
    REFERENCES users(user_id),

    FOREIGN KEY (event_id, category_id)
    REFERENCES ticket_categories(event_id, category_id),

    INDEX idx_waiting_list (
                               event_id,
                               category_id,
                               status,
                               created_at,
                               booking_id
                           )
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4
    COLLATE=utf8mb4_0900_ai_ci;



SHOW TABLES;