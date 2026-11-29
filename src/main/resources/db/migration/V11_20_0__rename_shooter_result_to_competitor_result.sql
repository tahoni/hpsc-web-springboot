-- =============================================================================================
-- V11.20.0 -- Rename shooter_result to competitor_result, along with the ShooterResult entity,
-- which is now CompetitorResult. The rows, columns and foreign keys are untouched: the foreign
-- keys and the unique key keep their fk_sr_ and uk_sr_ names, as renaming them would mean dropping
-- and re-adding each one.
-- =============================================================================================

RENAME TABLE shooter_result TO competitor_result;
