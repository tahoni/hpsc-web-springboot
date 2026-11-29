-- =============================================================================================
-- V11.18.0 -- Drop match_result. A competitor's result in a match overall, which V11.14.0 created
-- for the MatchResult entity, is no longer modelled, so the table goes together with the entity,
-- its repository, service and controller. match_result holds the foreign keys to ipsc_match,
-- competitor and match_competitor, so nothing references it and it can be dropped on its own.
-- =============================================================================================

DROP TABLE IF EXISTS match_result;
