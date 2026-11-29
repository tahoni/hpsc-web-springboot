-- =============================================================================================
-- V11.25.0 -- A competitor result's percentage is now the match competitor's percentage
-- multiplied by 100, and competitors are ranked by it, and a competitor log is now calculated
-- from the competitor results of the shooter log period's matches, so the competitor results and
-- competitor logs stored before this migration are out of date. Clearing date_calculated marks
-- each row as not yet calculated, which the competitor result and competitor log services treat
-- as out of date: the next calculation of a match or a shooter log period calculates it again by
-- the new rules, instead of returning the old results as they are, and so does the recalculation
-- at startup. No row is deleted, so the old results are still returned until then.
-- =============================================================================================

UPDATE competitor_result
SET date_calculated = NULL;

UPDATE competitor_log
SET date_calculated = NULL;
