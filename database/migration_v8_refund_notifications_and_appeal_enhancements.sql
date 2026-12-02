-- ============================================================================
-- BOX Cinema Migration v8: Persistent User Notifications & Appeal Enhancements
-- Idempotent MySQL 8.0+ migration (safe to run multiple times)
-- ============================================================================

-- 1. Create user_notifications table
CREATE TABLE IF NOT EXISTS user_notifications (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    event_type VARCHAR(60) NOT NULL,
    dedup_key VARCHAR(160) NOT NULL,
    title VARCHAR(255) NOT NULL,
    message TEXT NOT NULL,
    target_url VARCHAR(500) NULL,
    refund_request_id BIGINT NULL,
    appeal_id BIGINT NULL,
    is_read TINYINT(1) NOT NULL DEFAULT 0,
    read_at DATETIME NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_user_notifications_dedup UNIQUE (dedup_key),
    CONSTRAINT fk_un_user FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE,
    CONSTRAINT fk_un_refund_request FOREIGN KEY (refund_request_id) REFERENCES refund_requests(id) ON DELETE SET NULL,
    CONSTRAINT fk_un_appeal FOREIGN KEY (appeal_id) REFERENCES refund_appeals(id) ON DELETE SET NULL,
    INDEX idx_un_user_read_created (user_id, is_read, created_at DESC),
    INDEX idx_un_user_created (user_id, created_at DESC),
    INDEX idx_un_refund_request (refund_request_id),
    INDEX idx_un_appeal (appeal_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 2. Add internal_note, rejected_at, appeal_deadline_at to refund_requests (idempotent)
DROP PROCEDURE IF EXISTS boxcinema_v8_add_col;
DELIMITER //
CREATE PROCEDURE boxcinema_v8_add_col(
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

CALL boxcinema_v8_add_col('refund_requests', 'internal_note', 'TEXT NULL AFTER decision_note');
CALL boxcinema_v8_add_col('refund_requests', 'rejected_at', 'DATETIME NULL AFTER reviewed_at');
CALL boxcinema_v8_add_col('refund_requests', 'appeal_deadline_at', 'DATETIME NULL AFTER rejected_at');
CALL boxcinema_v8_add_col('refund_appeals', 'internal_note', 'TEXT NULL AFTER decision_note');

DROP PROCEDURE IF EXISTS boxcinema_v8_add_col;

-- 3. Backfill rejected_at and appeal_deadline_at (7 days) for already-rejected requests if null
UPDATE refund_requests
SET rejected_at = COALESCE(rejected_at, reviewed_at, updated_at, created_at),
    appeal_deadline_at = COALESCE(appeal_deadline_at, DATE_ADD(COALESCE(rejected_at, reviewed_at, updated_at, created_at), INTERVAL 7 DAY))
WHERE (request_status IN ('REJECTED', 'PAYOUT_REJECTED', 'INELIGIBLE') OR workflow_status = 'REJECTED')
  AND (rejected_at IS NULL OR appeal_deadline_at IS NULL);
