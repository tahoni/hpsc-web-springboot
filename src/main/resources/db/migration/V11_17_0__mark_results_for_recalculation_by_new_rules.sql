-- =============================================================================================
-- V11.17.0 -- Percentages are now cut off at their scale instead of rounded, and a competitor's
-- overall is calculated from the best six matches instead of the best four, so the shooter
-- results, match results and shooter log overall results stored before this migration are out of
-- date. Clearing date_calculated marks each row as not yet calculated, which the shooter result,
-- match result and shooter log overall services treat as out of date: the next calculation of a
-- match or a shooter log calculates it again by the new rules, instead of returning the old
-- results as they are. No row is deleted, so the old results are still returned until then.
-- =============================================================================================

UPDATE shooter_result
SET date_calculated = NULL;

UPDATE match_result
SET date_calculated = NULL;

UPDATE shooter_log_overall
SET date_calculated = NULL;
