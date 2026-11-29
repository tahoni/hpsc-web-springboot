-- =============================================================================================
-- V11.23.0 -- Empty competitor_log, and make it unique per shooter log, competitor and division,
-- instead of per shooter log and competitor. The rows are deleted, so every shooter log's
-- competitor logs are calculated again the next time they are calculated. competitor_log_match
-- holds a foreign key to competitor_log, which MySQL does not let a table be truncated through,
-- so competitor_log is emptied with a delete and its auto-increment is reset. The new unique key
-- is added before the old one is dropped, as the foreign key on shooter_log_id needs an index
-- that starts with shooter_log_id at every point.
-- =============================================================================================

TRUNCATE TABLE competitor_log_match;

DELETE FROM competitor_log;

ALTER TABLE competitor_log AUTO_INCREMENT = 1;

ALTER TABLE competitor_log
    ADD CONSTRAINT uk_cl_log_competitor_division UNIQUE (shooter_log_id, competitor_id, division);

ALTER TABLE competitor_log
    DROP INDEX uk_cl_log_competitor;
