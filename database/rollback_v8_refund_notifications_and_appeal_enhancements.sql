-- ============================================================================
-- BOX Cinema Rollback v8: Persistent User Notifications & Appeal Enhancements
-- ============================================================================

DROP TABLE IF EXISTS user_notifications;

DROP PROCEDURE IF EXISTS boxcinema_v8_drop_col;
DELIMITER //
CREATE PROCEDURE boxcinema_v8_drop_col(
    IN p_table VARCHAR(64),
    IN p_col VARCHAR(64)
)
BEGIN
    IF EXISTS (
        SELECT 1 FROM information_schema.COLUMNS
        WHERE TABLE_SCHEMA = DATABASE()
          AND TABLE_NAME = p_table
          AND COLUMN_NAME = p_col
    ) THEN
        SET @sql = CONCAT('ALTER TABLE `', p_table, '` DROP COLUMN `', p_col, '`');
        PREPARE stmt FROM @sql;
        EXECUTE stmt;
        DEALLOCATE PREPARE stmt;
    END IF;
END //
DELIMITER ;

CALL boxcinema_v8_drop_col('refund_appeals', 'internal_note');
CALL boxcinema_v8_drop_col('refund_requests', 'appeal_deadline_at');
CALL boxcinema_v8_drop_col('refund_requests', 'rejected_at');
CALL boxcinema_v8_drop_col('refund_requests', 'internal_note');

DROP PROCEDURE IF EXISTS boxcinema_v8_drop_col;
