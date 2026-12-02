-- ============================================================================
-- BOX Cinema Migration v10: F&B Compensation Cases, Incident Accountability Extensions,
-- Admin F&B Policy Config & Append-Only Financial Ledger
-- Idempotent MySQL 8.0+ migration (safe to run multiple times)
-- ============================================================================

-- 1. F&B Compensation Cases
CREATE TABLE IF NOT EXISTS fnb_compensation_cases (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    case_code VARCHAR(50) NOT NULL UNIQUE,
    cinema_id BIGINT NOT NULL,
    booking_id BIGINT NOT NULL,
    booking_food_item_id BIGINT NULL,
    booking_food_item_component_id BIGINT NULL,
    affected_item_label VARCHAR(200) NOT NULL,
    affected_quantity INT NOT NULL DEFAULT 1,
    issue_type VARCHAR(40) NOT NULL,
    status VARCHAR(40) NOT NULL DEFAULT 'REPORTED',
    compensation_type VARCHAR(40) NOT NULL DEFAULT 'NONE',
    offered_substitute_description VARCHAR(255) NULL,
    customer_decision VARCHAR(30) NULL,
    customer_decision_note TEXT NULL,
    customer_decided_at DATETIME NULL,
    replacement_scheduled_at DATETIME NULL,
    replacement_completed_at DATETIME NULL,
    food_safety_alert TINYINT(1) NOT NULL DEFAULT 0,
    requires_component_pricing_investigation TINYINT(1) NOT NULL DEFAULT 0,
    linked_refund_request_id BIGINT NULL,
    linked_incident_id BIGINT NULL,
    documented_exception_reason TEXT NULL,
    reported_by_user_id BIGINT NULL,
    verified_by_manager_id BIGINT NULL,
    manager_note TEXT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_fcc_cinema FOREIGN KEY (cinema_id) REFERENCES cinemas(cinema_id) ON DELETE RESTRICT,
    CONSTRAINT fk_fcc_booking FOREIGN KEY (booking_id) REFERENCES bookings(booking_id) ON DELETE RESTRICT,
    CONSTRAINT fk_fcc_refund FOREIGN KEY (linked_refund_request_id) REFERENCES refund_requests(id) ON DELETE SET NULL,
    CONSTRAINT fk_fcc_incident FOREIGN KEY (linked_incident_id) REFERENCES incident_reports(id) ON DELETE SET NULL,
    INDEX idx_fcc_cinema_status (cinema_id, status),
    INDEX idx_fcc_booking (booking_id),
    INDEX idx_fcc_issue (issue_type, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 2. Immutable Append-Only Refund & Compensation Financial Ledger
CREATE TABLE IF NOT EXISTS refund_financial_ledger (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    entry_code VARCHAR(60) NOT NULL UNIQUE,
    idempotency_key VARCHAR(120) NOT NULL UNIQUE,
    event_type VARCHAR(50) NOT NULL,
    cinema_id BIGINT NULL,
    booking_id BIGINT NULL,
    refund_request_id BIGINT NULL,
    fnb_case_id BIGINT NULL,
    payout_transaction_id BIGINT NULL,
    voucher_recovery_id BIGINT NULL,
    actor_user_id BIGINT NULL,
    actor_role VARCHAR(30) NULL,
    amount_vnd BIGINT NOT NULL DEFAULT 0,
    voucher_value_vnd BIGINT NOT NULL DEFAULT 0,
    fee_vnd BIGINT NOT NULL DEFAULT 0,
    currency VARCHAR(10) NOT NULL DEFAULT 'VND',
    details_json LONGTEXT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_rfl_cinema_created (cinema_id, created_at DESC),
    INDEX idx_rfl_refund (refund_request_id),
    INDEX idx_rfl_event_type (event_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 3. Admin-Configurable F&B Complaint Window Policy
CREATE TABLE IF NOT EXISTS fnb_policy_configs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    config_key VARCHAR(80) NOT NULL UNIQUE,
    config_value VARCHAR(255) NOT NULL,
    description VARCHAR(255) NULL,
    updated_by_admin_id BIGINT NULL,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT IGNORE INTO fnb_policy_configs (config_key, config_value, description)
VALUES (
    'FNB_COMPLAINT_WINDOW_HOURS',
    '24',
    'Default post-fulfillment complaint window (hours) for delivered wrong/missing/faulty F&B items. Paid-but-unavailable items are always eligible immediately without ticket show-end delay.'
);

-- 4. Extend incident_reports & staff_error_logs idempotently
DROP PROCEDURE IF EXISTS boxcinema_v10_add_col;
DELIMITER //
CREATE PROCEDURE boxcinema_v10_add_col(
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
DELIMITER ;

CALL boxcinema_v10_add_col('incident_reports', 'cause_classification', 'VARCHAR(50) NULL');
CALL boxcinema_v10_add_col('incident_reports', 'affected_product_label', 'VARCHAR(200) NULL');
CALL boxcinema_v10_add_col('incident_reports', 'implicated_staff_user_id', 'BIGINT NULL');
CALL boxcinema_v10_add_col('incident_reports', 'implicated_staff_name_snapshot', 'VARCHAR(150) NULL');
CALL boxcinema_v10_add_col('incident_reports', 'implicated_staff_role_snapshot', 'VARCHAR(50) NULL');
CALL boxcinema_v10_add_col('incident_reports', 'shift_info', 'VARCHAR(120) NULL');
CALL boxcinema_v10_add_col('incident_reports', 'pos_transaction_ref', 'VARCHAR(120) NULL');
CALL boxcinema_v10_add_col('incident_reports', 'order_created_at_snapshot', 'DATETIME NULL');
CALL boxcinema_v10_add_col('incident_reports', 'preparation_time_snapshot', 'DATETIME NULL');
CALL boxcinema_v10_add_col('incident_reports', 'delivery_time_snapshot', 'DATETIME NULL');
CALL boxcinema_v10_add_col('incident_reports', 'staff_explanation', 'TEXT NULL');
CALL boxcinema_v10_add_col('incident_reports', 'staff_explanation_requested_at', 'DATETIME NULL');
CALL boxcinema_v10_add_col('incident_reports', 'staff_explanation_submitted_at', 'DATETIME NULL');
CALL boxcinema_v10_add_col('incident_reports', 'witness_info', 'TEXT NULL');
CALL boxcinema_v10_add_col('incident_reports', 'manager_findings', 'TEXT NULL');
CALL boxcinema_v10_add_col('incident_reports', 'compensation_decision', 'VARCHAR(60) NULL');
CALL boxcinema_v10_add_col('incident_reports', 'linked_refund_request_id', 'BIGINT NULL');
CALL boxcinema_v10_add_col('incident_reports', 'missing_evidence_notes', 'TEXT NULL');
CALL boxcinema_v10_add_col('incident_reports', 'hr_accountability_status', 'VARCHAR(40) NULL');

CALL boxcinema_v10_add_col('staff_error_logs', 'employee_name_snapshot', 'VARCHAR(150) NULL');
CALL boxcinema_v10_add_col('staff_error_logs', 'employee_role_snapshot', 'VARCHAR(50) NULL');
CALL boxcinema_v10_add_col('staff_error_logs', 'shift_info', 'VARCHAR(120) NULL');
CALL boxcinema_v10_add_col('staff_error_logs', 'compensation_cost_vnd', 'BIGINT NOT NULL DEFAULT 0');

DROP PROCEDURE IF EXISTS boxcinema_v10_add_col;
