CREATE EXTENSION IF NOT EXISTS btree_gist;

ALTER TABLE date_block
    ADD CONSTRAINT date_block_no_overlap
    EXCLUDE USING gist (
        listing_id WITH =,
        daterange(start_date, end_date, '[)') WITH &&
    );
