-- ============================================================================
-- BOX Cinema Rollback v10: F&B Compensation, Incident Extensions, Policy & Ledger
-- ============================================================================

DROP TABLE IF EXISTS refund_financial_ledger;
DROP TABLE IF EXISTS fnb_compensation_cases;
DROP TABLE IF EXISTS fnb_policy_configs;

DROP PROCEDURE IF EXISTS boxcinema_v10_drop_col;
DELIMITER //
CREATE PROCEDURE boxcinema_v10_drop_col(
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

CALL boxcinema_v10_drop_col('incident_reports', 'cause_classification');
CALL boxcinema_v10_drop_col('incident_reports', 'affected_product_label');
CALL boxcinema_v10_drop_col('incident_reports', 'implicated_staff_user_id');
CALL boxcinema_v10_drop_col('incident_reports', 'implicated_staff_name_snapshot');
CALL boxcinema_v10_drop_col('incident_reports', 'implicated_staff_role_snapshot');
CALL boxcinema_v10_drop_col('incident_reports', 'shift_info');
CALL boxcinema_v10_drop_col('incident_reports', 'pos_transaction_ref');
CALL boxcinema_v10_drop_col('incident_reports', 'order_created_at_snapshot');
CALL boxcinema_v10_drop_col('incident_reports', 'preparation_time_snapshot');
CALL boxcinema_v10_drop_col('incident_reports', 'delivery_time_snapshot');
CALL boxcinema_v10_drop_col('incident_reports', 'staff_explanation');
CALL boxcinema_v10_drop_col('incident_reports', 'staff_explanation_requested_at');
CALL boxcinema_v10_drop_col('incident_reports', 'staff_explanation_submitted_at');
CALL boxcinema_v10_drop_col('incident_reports', 'witness_info');
CALL boxcinema_v10_drop_col('incident_reports', 'manager_findings');
CALL boxcinema_v10_drop_col('incident_reports', 'compensation_decision');
CALL boxcinema_v10_drop_col('incident_reports', 'linked_refund_request_id');
CALL boxcinema_v10_drop_col('incident_reports', 'missing_evidence_notes');
CALL boxcinema_v10_drop_col('incident_reports', 'hr_accountability_status');

CALL boxcinema_v10_drop_col('staff_error_logs', 'employee_name_snapshot');
CALL boxcinema_v10_drop_col('staff_error_logs', 'employee_role_snapshot');
CALL boxcinema_v10_drop_col('staff_error_logs', 'shift_info');
CALL boxcinema_v10_drop_col('staff_error_logs', 'compensation_cost_vnd');

DROP PROCEDURE IF EXISTS boxcinema_v10_drop_col;
