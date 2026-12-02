-- ============================================================================
-- BOX Cinema Migration v11: Mass Incident, Showtime Cancellation & Bulk Refund Workflow
-- Idempotent MySQL 8.0+ migration (safe to run multiple times)
-- ============================================================================

-- 1. Helper procedures for idempotent column and index additions
DROP PROCEDURE IF EXISTS boxcinema_v11_add_col;
DROP PROCEDURE IF EXISTS boxcinema_v11_add_idx;
DELIMITER //
CREATE PROCEDURE boxcinema_v11_add_col(
    IN p_table VARCHAR(64),
    IN p_col VARCHAR(64),
    IN p_def VARCHAR(512)
)
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM information_schema.COLUMNS
        WHERE TABLE_SCHEMA = DATABASE()
          AND TABLE_NAME = p_table
          AND COLUMN_NAME = p_col
    ) THEN
        SET @sql = CONCAT('ALTER TABLE `', p_table, '` ADD COLUMN `', p_col, '` ', p_def);
        PREPARE stmt FROM @sql;
        EXECUTE stmt;
        DEALLOCATE PREPARE stmt;
    END IF;
END //

CREATE PROCEDURE boxcinema_v11_add_idx(
    IN p_table VARCHAR(64),
    IN p_idx VARCHAR(64),
    IN p_cols VARCHAR(255)
)
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM information_schema.STATISTICS
        WHERE TABLE_SCHEMA = DATABASE()
          AND TABLE_NAME = p_table
          AND INDEX_NAME = p_idx
    ) THEN
        SET @sql = CONCAT('ALTER TABLE `', p_table, '` ADD INDEX `', p_idx, '` (', p_cols, ')');
        PREPARE stmt FROM @sql;
        EXECUTE stmt;
        DEALLOCATE PREPARE stmt;
    END IF;
END //
DELIMITER ;

-- 2. Extend incident_reports for Screening Cancellation & Mass Incident lifecycle tracking
CALL boxcinema_v11_add_col('incident_reports', 'discovered_at', 'DATETIME NULL');
CALL boxcinema_v11_add_col('incident_reports', 'confirmed_at', 'DATETIME NULL');
CALL boxcinema_v11_add_col('incident_reports', 'confirmed_by_user_id', 'BIGINT NULL');
CALL boxcinema_v11_add_col('incident_reports', 'customer_facing_explanation', 'TEXT NULL');
CALL boxcinema_v11_add_col('incident_reports', 'responsible_department', 'VARCHAR(80) NULL');
CALL boxcinema_v11_add_col('incident_reports', 'mass_incident_lifecycle_status', 'VARCHAR(40) NULL');
CALL boxcinema_v11_add_col('incident_reports', 'first_notice_sent_at', 'DATETIME NULL');
CALL boxcinema_v11_add_col('incident_reports', 'notice_minutes_before_showtime', 'INT NULL');
CALL boxcinema_v11_add_col('incident_reports', 'internal_waste_cost_vnd', 'DECIMAL(12,2) NOT NULL DEFAULT 0.00');
CALL boxcinema_v11_add_idx('incident_reports', 'idx_ir_mass_lifecycle', '`mass_incident_lifecycle_status`, `cinema_id`');

-- 3. Extend email_outbox for Incident-level mass notification tracking & retry filtering
CALL boxcinema_v11_add_col('email_outbox', 'incident_id', 'BIGINT NULL');
CALL boxcinema_v11_add_col('email_outbox', 'template_version', 'VARCHAR(30) NULL');
CALL boxcinema_v11_add_col('email_outbox', 'last_attempt_at', 'DATETIME NULL');
CALL boxcinema_v11_add_idx('email_outbox', 'idx_email_outbox_incident_status', '`incident_id`, `status`');

DROP PROCEDURE IF EXISTS boxcinema_v11_add_col;
DROP PROCEDURE IF EXISTS boxcinema_v11_add_idx;

-- 4. Affected showtimes joined explicitly to a screening cancellation Incident
CREATE TABLE IF NOT EXISTS incident_affected_showtimes (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    incident_report_id BIGINT NOT NULL,
    showtime_id BIGINT NOT NULL,
    cinema_id BIGINT NOT NULL,
    movie_id BIGINT NULL,
    room_id BIGINT NULL,
    scheduled_start_at DATETIME NULL,
    scheduled_end_at DATETIME NULL,
    previous_showtime_status VARCHAR(30) NULL,
    cancelled_at DATETIME NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uq_incident_affected_showtime (incident_report_id, showtime_id),
    INDEX idx_ias_showtime (showtime_id),
    INDEX idx_ias_cinema_start (cinema_id, scheduled_start_at),
    CONSTRAINT fk_ias_incident FOREIGN KEY (incident_report_id) REFERENCES incident_reports(id) ON DELETE CASCADE,
    CONSTRAINT fk_ias_showtime FOREIGN KEY (showtime_id) REFERENCES showtimes(showtime_id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 5. Affected bookings per Incident (idempotent link + Ticket/F&B/Voucher/Waste snapshot)
CREATE TABLE IF NOT EXISTS incident_affected_bookings (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    incident_report_id BIGINT NOT NULL,
    booking_id BIGINT NOT NULL,
    showtime_id BIGINT NOT NULL,
    refund_request_id BIGINT NULL,
    ticket_count INT NOT NULL DEFAULT 0,
    ticket_eligible_cash_vnd DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    fnb_eligible_cash_vnd DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    eligible_voucher_vnd DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    fnb_fulfillment_case VARCHAR(40) NOT NULL DEFAULT 'NONE',
    internal_waste_cost_vnd DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    exclusion_note TEXT NULL,
    customer_notified_at DATETIME NULL,
    email_outbox_id BIGINT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uq_incident_affected_booking (incident_report_id, booking_id),
    INDEX idx_iab_refund (refund_request_id),
    INDEX idx_iab_booking (booking_id),
    CONSTRAINT fk_iab_incident FOREIGN KEY (incident_report_id) REFERENCES incident_reports(id) ON DELETE CASCADE,
    CONSTRAINT fk_iab_booking FOREIGN KEY (booking_id) REFERENCES bookings(booking_id) ON DELETE RESTRICT,
    CONSTRAINT fk_iab_refund FOREIGN KEY (refund_request_id) REFERENCES refund_requests(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
