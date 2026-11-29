-- =============================================================================================
-- V11.19.0 -- Add shooter_log.best_matches_count, the number of a competitor's best matches in
-- the shooter log that count towards their overall percentage. It is nullable, so existing
-- shooter logs have none set.
-- =============================================================================================

ALTER TABLE shooter_log
    ADD COLUMN best_matches_count INT NULL AFTER end_date;
