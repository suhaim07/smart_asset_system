-- ============================================================================
-- Smart Asset Warranty, Service & Maintenance Management System
-- MySQL 8 Relational Database Schema
-- ============================================================================

CREATE DATABASE IF NOT EXISTS smart_asset_db
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE smart_asset_db;

-- 1. Users Table (Account Isolation & Authentication)
CREATE TABLE IF NOT EXISTS users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(150) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    phone VARCHAR(30),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 2. Assets & Products Table (with Purchase & Warranty Metadata)
CREATE TABLE IF NOT EXISTS assets (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    name VARCHAR(180) NOT NULL,
    category VARCHAR(60) NOT NULL,
    brand VARCHAR(100),
    model_number VARCHAR(100),
    serial_number VARCHAR(120),
    purchase_date DATE NOT NULL,
    purchase_price DOUBLE DEFAULT 0.0,
    vendor VARCHAR(150),
    warranty_provider VARCHAR(150),
    warranty_duration_months INT NOT NULL DEFAULT 12,
    warranty_expiry_date DATE NOT NULL,
    warranty_terms TEXT,
    notes TEXT,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_assets_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_assets_user (user_id),
    INDEX idx_assets_expiry (warranty_expiry_date)
);

-- 3. Uploaded Documents (Purchase Bills, Warranty Cards, Invoices)
CREATE TABLE IF NOT EXISTS document_files (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    asset_id BIGINT NOT NULL,
    doc_type VARCHAR(40) NOT NULL,
    file_name VARCHAR(255) NOT NULL,
    stored_name VARCHAR(255) NOT NULL,
    content_type VARCHAR(120),
    file_size BIGINT DEFAULT 0,
    uploaded_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_docs_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_docs_asset FOREIGN KEY (asset_id) REFERENCES assets(id) ON DELETE CASCADE
);

-- 4. Warranty Claims Table
CREATE TABLE IF NOT EXISTS warranty_claims (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    asset_id BIGINT NOT NULL,
    claim_number VARCHAR(60) NOT NULL,
    claim_date DATE NOT NULL,
    issue_description TEXT NOT NULL,
    service_center VARCHAR(180),
    status VARCHAR(40) NOT NULL DEFAULT 'SUBMITTED',
    estimated_coverage DOUBLE DEFAULT 0.0,
    resolution_notes TEXT,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_claims_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_claims_asset FOREIGN KEY (asset_id) REFERENCES assets(id) ON DELETE CASCADE
);

-- 5. Service & Repair History Table
CREATE TABLE IF NOT EXISTS service_records (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    asset_id BIGINT NOT NULL,
    service_date DATE NOT NULL,
    service_type VARCHAR(60) NOT NULL,
    provider_name VARCHAR(150),
    cost DOUBLE DEFAULT 0.0,
    parts_replaced VARCHAR(255),
    notes TEXT,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_service_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_service_asset FOREIGN KEY (asset_id) REFERENCES assets(id) ON DELETE CASCADE
);

-- 6. Maintenance Schedules & Reminders Table
CREATE TABLE IF NOT EXISTS maintenance_schedules (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    asset_id BIGINT NOT NULL,
    task_name VARCHAR(160) NOT NULL,
    interval_days INT NOT NULL DEFAULT 90,
    last_completed_date DATE,
    next_due_date DATE NOT NULL,
    reminder_days_before INT NOT NULL DEFAULT 7,
    priority VARCHAR(20) NOT NULL DEFAULT 'MEDIUM',
    active BOOLEAN NOT NULL DEFAULT TRUE,
    notes TEXT,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_maint_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_maint_asset FOREIGN KEY (asset_id) REFERENCES assets(id) ON DELETE CASCADE,
    INDEX idx_maint_due (next_due_date)
);

