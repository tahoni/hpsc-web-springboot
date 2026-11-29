-- =============================================================================================
-- V11.24.0 -- Rename shooter_log to shooter_log_period, and its join table shooter_log_match to
-- shooter_log_period_match, along with the ShooterLog entity, which is now ShooterLogPeriod. The
-- shooter_log_id column of the join table and of competitor_log becomes shooter_log_period_id,
-- and the foreign keys, unique key and index named after the old names are renamed to match. A
-- foreign key can only be renamed by dropping and adding it, so the foreign keys are dropped
-- first and added again at the end. The rows are untouched.
-- =============================================================================================

ALTER TABLE shooter_log_match
    DROP FOREIGN KEY fk_slm_shooter_log,
    DROP FOREIGN KEY fk_slm_match;

ALTER TABLE competitor_log
    DROP FOREIGN KEY fk_cl_shooter_log;

RENAME TABLE shooter_log TO shooter_log_period,
    shooter_log_match TO shooter_log_period_match;

ALTER TABLE shooter_log_period_match
    RENAME COLUMN shooter_log_id TO shooter_log_period_id,
    RENAME INDEX idx_slm_match TO idx_slpm_match;

ALTER TABLE competitor_log
    RENAME COLUMN shooter_log_id TO shooter_log_period_id,
    RENAME INDEX uk_cl_log_competitor_division TO uk_cl_period_competitor_division;

ALTER TABLE shooter_log_period_match
    ADD CONSTRAINT fk_slpm_shooter_log_period FOREIGN KEY (shooter_log_period_id) REFERENCES shooter_log_period (id),
    ADD CONSTRAINT fk_slpm_match FOREIGN KEY (match_id) REFERENCES ipsc_match (id);

ALTER TABLE competitor_log
    ADD CONSTRAINT fk_cl_shooter_log_period FOREIGN KEY (shooter_log_period_id) REFERENCES shooter_log_period (id);
