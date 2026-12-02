-- ============================================================================
-- BOX Cinema Migration v9: Admin Manager Governance, Cinema Assignments, Handover & Anomaly Alerts
-- Idempotent MySQL 8.0+ migration (safe to run multiple times)
-- ============================================================================

-- 1. Manager Cinema Assignments (Full lifecycle & historical audit)
CREATE TABLE IF NOT EXISTS manager_cinema_assignments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    manager_user_id BIGINT NOT NULL,
    cinema_id BIGINT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    active_pair_lock VARCHAR(80) NULL,
    effective_start_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    effective_end_at DATETIME NULL,
    assigned_by_admin_id BIGINT NULL,
    ended_by_admin_id BIGINT NULL,
    assignment_reason TEXT NULL,
    end_reason TEXT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_mca_active_pair UNIQUE (active_pair_lock),
    CONSTRAINT fk_mca_manager FOREIGN KEY (manager_user_id) REFERENCES users(user_id) ON DELETE RESTRICT,
    CONSTRAINT fk_mca_cinema FOREIGN KEY (cinema_id) REFERENCES cinemas(cinema_id) ON DELETE RESTRICT,
    CONSTRAINT fk_mca_assigned_by FOREIGN KEY (assigned_by_admin_id) REFERENCES users(user_id) ON DELETE SET NULL,
    CONSTRAINT fk_mca_ended_by FOREIGN KEY (ended_by_admin_id) REFERENCES users(user_id) ON DELETE SET NULL,
    INDEX idx_mca_manager_status (manager_user_id, status),
    INDEX idx_mca_cinema_status (cinema_id, status),
    INDEX idx_mca_created (created_at DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 2. Manager Handovers (Safe transition & outstanding workload snapshot)
CREATE TABLE IF NOT EXISTS manager_handovers (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    handover_code VARCHAR(50) NOT NULL UNIQUE,
    cinema_id BIGINT NOT NULL,
    outgoing_manager_id BIGINT NULL,
    incoming_manager_id BIGINT NULL,
    incoming_admin_id BIGINT NULL,
    handover_type VARCHAR(40) NOT NULL,
    effective_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    performed_by_admin_id BIGINT NOT NULL,
    reason TEXT NOT NULL,
    pending_refunds_count INT NOT NULL DEFAULT 0,
    under_verification_count INT NOT NULL DEFAULT 0,
    waiting_info_count INT NOT NULL DEFAULT 0,
    awaiting_payout_count INT NOT NULL DEFAULT 0,
    pending_appeals_count INT NOT NULL DEFAULT 0,
    active_incidents_count INT NOT NULL DEFAULT 0,
    processing_payouts_count INT NOT NULL DEFAULT 0,
    unknown_payouts_count INT NOT NULL DEFAULT 0,
    failed_payouts_count INT NOT NULL DEFAULT 0,
    snapshot_json LONGTEXT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_mh_cinema FOREIGN KEY (cinema_id) REFERENCES cinemas(cinema_id) ON DELETE RESTRICT,
    CONSTRAINT fk_mh_outgoing FOREIGN KEY (outgoing_manager_id) REFERENCES users(user_id) ON DELETE SET NULL,
    CONSTRAINT fk_mh_incoming_mgr FOREIGN KEY (incoming_manager_id) REFERENCES users(user_id) ON DELETE SET NULL,
    CONSTRAINT fk_mh_incoming_adm FOREIGN KEY (incoming_admin_id) REFERENCES users(user_id) ON DELETE SET NULL,
    CONSTRAINT fk_mh_performed_by FOREIGN KEY (performed_by_admin_id) REFERENCES users(user_id) ON DELETE RESTRICT,
    INDEX idx_mh_cinema_created (cinema_id, created_at DESC),
    INDEX idx_mh_outgoing (outgoing_manager_id),
    INDEX idx_mh_incoming (incoming_manager_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 3. Operational & Financial Anomaly Alerts (Signal-only investigative alerts)
CREATE TABLE IF NOT EXISTS operational_anomaly_alerts (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    alert_code VARCHAR(50) NOT NULL UNIQUE,
    alert_type VARCHAR(60) NOT NULL,
    severity VARCHAR(20) NOT NULL DEFAULT 'MEDIUM',
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    cinema_id BIGINT NULL,
    manager_user_id BIGINT NULL,
    refund_request_id BIGINT NULL,
    appeal_id BIGINT NULL,
    incident_id BIGINT NULL,
    payout_transaction_id BIGINT NULL,
    title VARCHAR(255) NOT NULL,
    description TEXT NOT NULL,
    evidence_json LONGTEXT NULL,
    dedup_key VARCHAR(160) NOT NULL UNIQUE,
    detected_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    resolved_by_admin_id BIGINT NULL,
    resolved_at DATETIME NULL,
    resolution_note TEXT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_oaa_status_sev (status, severity, detected_at DESC),
    INDEX idx_oaa_cinema (cinema_id),
    INDEX idx_oaa_manager (manager_user_id),
    INDEX idx_oaa_type (alert_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 4. Add last_login_at column to users (idempotent)
DROP PROCEDURE IF EXISTS boxcinema_v9_add_col;
DELIMITER //
CREATE PROCEDURE boxcinema_v9_add_col(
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

CALL boxcinema_v9_add_col('users', 'last_login_at', 'DATETIME NULL AFTER account_status');

DROP PROCEDURE IF EXISTS boxcinema_v9_add_col;

-- 5. Backfill active Manager cinema assignments from existing users table
INSERT IGNORE INTO manager_cinema_assignments (
    manager_user_id,
    cinema_id,
    status,
    active_pair_lock,
    effective_start_at,
    assignment_reason
)
SELECT
    u.user_id,
    u.cinema_id,
    'ACTIVE',
    CONCAT(u.user_id, ':', u.cinema_id),
    COALESCE(u.updated_at, u.created_at, NOW()),
    'Backfilled active Cinema assignment from legacy users.cinema_id'
FROM users u
JOIN cinemas c ON c.cinema_id = u.cinema_id
WHERE UPPER(u.role) = 'MANAGER'
  AND u.cinema_id IS NOT NULL;
