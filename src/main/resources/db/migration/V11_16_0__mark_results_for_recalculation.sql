-- =============================================================================================
-- V11.16.0 -- Shooter results, match results and shooter log overall results now include
-- competitors who are not verified, and a shooter log's overall results are calculated from the
-- match competitors, so the results stored before this migration are out of date. Clearing
-- date_calculated marks each row as not yet calculated, which the shooter result, match result and
-- shooter log overall services treat as out of date: the next calculation of a match or a
-- shooter log calculates it again, instead of returning the old results as they are. No row is
-- deleted, so the old results are still returned until then.
-- =============================================================================================

UPDATE shooter_result
SET date_calculated = NULL;

UPDATE match_result
SET date_calculated = NULL;

UPDATE shooter_log_overall
SET date_calculated = NULL;
