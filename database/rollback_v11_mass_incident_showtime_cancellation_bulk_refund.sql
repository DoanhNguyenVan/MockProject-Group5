-- ============================================================================
-- Rollback v11: Mass Incident, Showtime Cancellation & Bulk Refund Workflow
-- ============================================================================

DROP TABLE IF EXISTS incident_affected_bookings;
DROP TABLE IF EXISTS incident_affected_showtimes;

DROP PROCEDURE IF EXISTS boxcinema_v11_drop_col;
DELIMITER //
CREATE PROCEDURE boxcinema_v11_drop_col(IN p_table VARCHAR(64), IN p_col VARCHAR(64))
BEGIN
    IF EXISTS (
        SELECT 1 FROM information_schema.COLUMNS
        WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = p_table AND COLUMN_NAME = p_col
    ) THEN
        SET @sql = CONCAT('ALTER TABLE `', p_table, '` DROP COLUMN `', p_col, '`');
        PREPARE stmt FROM @sql;
        EXECUTE stmt;
        DEALLOCATE PREPARE stmt;
    END IF;
END //
DELIMITER ;

CALL boxcinema_v11_drop_col('email_outbox', 'last_attempt_at');
CALL boxcinema_v11_drop_col('email_outbox', 'template_version');
CALL boxcinema_v11_drop_col('email_outbox', 'incident_id');

CALL boxcinema_v11_drop_col('incident_reports', 'internal_waste_cost_vnd');
CALL boxcinema_v11_drop_col('incident_reports', 'notice_minutes_before_showtime');
CALL boxcinema_v11_drop_col('incident_reports', 'first_notice_sent_at');
CALL boxcinema_v11_drop_col('incident_reports', 'mass_incident_lifecycle_status');
CALL boxcinema_v11_drop_col('incident_reports', 'responsible_department');
CALL boxcinema_v11_drop_col('incident_reports', 'customer_facing_explanation');
CALL boxcinema_v11_drop_col('incident_reports', 'confirmed_by_user_id');
CALL boxcinema_v11_drop_col('incident_reports', 'confirmed_at');
CALL boxcinema_v11_drop_col('incident_reports', 'discovered_at');

DROP PROCEDURE IF EXISTS boxcinema_v11_drop_col;
