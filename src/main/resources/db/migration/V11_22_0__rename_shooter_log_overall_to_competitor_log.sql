-- =============================================================================================
-- V11.22.0 -- Rename shooter_log_overall to competitor_log, and its join table
-- shooter_log_overall_match to competitor_log_match, along with the ShooterLogOverall entity,
-- which is now CompetitorLog. The join table's shooter_log_overall_id column becomes
-- competitor_log_id, and the foreign keys, unique key and index named after the old names are
-- renamed to match. A foreign key can only be renamed by dropping and adding it, so the foreign
-- keys are dropped first and added again at the end. The rows are untouched.
-- =============================================================================================

ALTER TABLE shooter_log_overall_match
    DROP FOREIGN KEY fk_slom_shooter_log_overall,
    DROP FOREIGN KEY fk_slom_match;

ALTER TABLE shooter_log_overall
    DROP FOREIGN KEY fk_slo_shooter_log,
    DROP FOREIGN KEY fk_slo_competitor;

RENAME TABLE shooter_log_overall TO competitor_log,
    shooter_log_overall_match TO competitor_log_match;

ALTER TABLE competitor_log
    RENAME INDEX uk_slo_log_competitor TO uk_cl_log_competitor;

ALTER TABLE competitor_log_match
    RENAME COLUMN shooter_log_overall_id TO competitor_log_id,
    RENAME INDEX idx_slom_match TO idx_clm_match;

ALTER TABLE competitor_log
    ADD CONSTRAINT fk_cl_shooter_log FOREIGN KEY (shooter_log_id) REFERENCES shooter_log (id),
    ADD CONSTRAINT fk_cl_competitor FOREIGN KEY (competitor_id) REFERENCES competitor (id);

ALTER TABLE competitor_log_match
    ADD CONSTRAINT fk_clm_competitor_log FOREIGN KEY (competitor_log_id) REFERENCES competitor_log (id),
    ADD CONSTRAINT fk_clm_match FOREIGN KEY (match_id) REFERENCES ipsc_match (id);
