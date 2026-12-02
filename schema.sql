-- Railway Reservation Application - Evaluation 2 schema (MySQL 8+)
-- The application creates these tables automatically on first run.
-- This file is provided for reference / manual setup.

CREATE DATABASE IF NOT EXISTS railway_reservation;
USE railway_reservation;

CREATE TABLE IF NOT EXISTS trains (
    train_no        VARCHAR(16) PRIMARY KEY,
    train_name      VARCHAR(100) NOT NULL,
    source          VARCHAR(60) NOT NULL,
    destination     VARCHAR(60) NOT NULL,
    departure_time  VARCHAR(8) NOT NULL,
    arrival_time    VARCHAR(8) NOT NULL,
    base_fare       DECIMAL(10,2) NOT NULL,
    total_seats     INT NOT NULL,
    available_seats INT NOT NULL CHECK (available_seats >= 0)
);

CREATE TABLE IF NOT EXISTS tickets (
    pnr              VARCHAR(20) PRIMARY KEY,
    train_no         VARCHAR(16) NOT NULL,
    ticket_type      VARCHAR(20) NOT NULL,
    status           VARCHAR(20) NOT NULL,
    total_fare       DECIMAL(10,2) NOT NULL,
    booking_time     TIMESTAMP NOT NULL,
    waiting_position INT,
    FOREIGN KEY (train_no) REFERENCES trains(train_no)
);

CREATE TABLE IF NOT EXISTS passengers (
    pnr              VARCHAR(20) NOT NULL,
    passenger_index  INT NOT NULL,
    name             VARCHAR(100) NOT NULL,
    age              INT NOT NULL,
    gender           CHAR(1) NOT NULL,
    berth_preference VARCHAR(24) NOT NULL,
    passenger_type   VARCHAR(24) NOT NULL,
    assigned_berth   VARCHAR(10),
    PRIMARY KEY (pnr, passenger_index),
    FOREIGN KEY (pnr) REFERENCES tickets(pnr) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS berth_allocations (
    train_no VARCHAR(16) NOT NULL,
    berth    VARCHAR(10) NOT NULL,
    pnr      VARCHAR(20) NOT NULL,
    PRIMARY KEY (train_no, berth),
    FOREIGN KEY (train_no) REFERENCES trains(train_no),
    FOREIGN KEY (pnr) REFERENCES tickets(pnr) ON DELETE CASCADE
);
