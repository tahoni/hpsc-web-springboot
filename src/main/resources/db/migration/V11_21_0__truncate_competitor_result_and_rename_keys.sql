-- =============================================================================================
-- V11.21.0 -- Empty competitor_result, and rename its foreign keys and unique key from the
-- fk_sr_ and uk_sr_ names of its old name, shooter_result, to fk_cr_ and uk_cr_. The rows are
-- deleted, so every match is calculated again the next time its competitor results are
-- calculated. A foreign key can only be renamed by dropping and adding it, and each one has an
-- index of the same name, which is renamed as well. The foreign key on match_id uses the
-- unique key as its index, so only the unique key is renamed for it.
-- =============================================================================================

TRUNCATE TABLE competitor_result;

ALTER TABLE competitor_result
    DROP FOREIGN KEY fk_sr_match,
    DROP FOREIGN KEY fk_sr_competitor,
    DROP FOREIGN KEY fk_sr_match_competitor;

ALTER TABLE competitor_result
    RENAME INDEX uk_sr_match_match_competitor TO uk_cr_match_match_competitor,
    RENAME INDEX fk_sr_competitor TO fk_cr_competitor,
    RENAME INDEX fk_sr_match_competitor TO fk_cr_match_competitor;

ALTER TABLE competitor_result
    ADD CONSTRAINT fk_cr_match FOREIGN KEY (match_id) REFERENCES ipsc_match (id),
    ADD CONSTRAINT fk_cr_competitor FOREIGN KEY (competitor_id) REFERENCES competitor (id),
    ADD CONSTRAINT fk_cr_match_competitor FOREIGN KEY (match_competitor_id) REFERENCES match_competitor (id);
