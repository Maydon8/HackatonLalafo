CREATE TABLE listing (
    id             UUID PRIMARY KEY,
    title          VARCHAR(200) NOT NULL,
    city           VARCHAR(100) NOT NULL,
    address        VARCHAR(300),
    capacity       INT NOT NULL,
    owner_contact  VARCHAR(100)
);

CREATE TABLE pricing_policy (
    listing_id  UUID PRIMARY KEY REFERENCES listing(id) ON DELETE CASCADE,
    policy_json TEXT NOT NULL
);

CREATE TABLE date_block (
    id          UUID PRIMARY KEY,
    listing_id  UUID NOT NULL REFERENCES listing(id) ON DELETE CASCADE,
    start_date  DATE NOT NULL,
    end_date    DATE NOT NULL,           -- не включая (дата выезда)
    type        VARCHAR(20) NOT NULL,    -- BOOKED | BLOCKED
    note        VARCHAR(300),
    CHECK (end_date > start_date)
);
CREATE INDEX idx_block_listing_dates ON date_block(listing_id, start_date, end_date);
