-- ============================================================================
-- BOX Cinema Rollback v9: Admin Manager Governance & Anomaly Alerts
-- ============================================================================

DROP TABLE IF EXISTS operational_anomaly_alerts;
DROP TABLE IF EXISTS manager_handovers;
DROP TABLE IF EXISTS manager_cinema_assignments;

DROP PROCEDURE IF EXISTS boxcinema_v9_drop_col;
DELIMITER //
CREATE PROCEDURE boxcinema_v9_drop_col(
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

CALL boxcinema_v9_drop_col('users', 'last_login_at');
DROP PROCEDURE IF EXISTS boxcinema_v9_drop_col;
