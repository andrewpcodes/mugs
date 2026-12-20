-- v1 schema: owner profiles, mugs and fills. Every row belongs to one owner, the Supabase user id.

CREATE TABLE mug_owners
(
    id           UUID PRIMARY KEY,
    display_name TEXT        NOT NULL CHECK (char_length(display_name) BETWEEN 1 AND 50),
    email        TEXT,
    avatar_url   TEXT,
    home_venue   TEXT CHECK (char_length(home_venue) <= 100),
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE mugs
(
    id                   BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    owner_id             UUID          NOT NULL REFERENCES mug_owners (id) ON DELETE CASCADE,
    mug_number           TEXT          NOT NULL CHECK (char_length(mug_number) BETWEEN 1 AND 20),
    venue                TEXT          NOT NULL CHECK (char_length(venue) BETWEEN 1 AND 100),
    size_ounces          NUMERIC(5, 1) NOT NULL CHECK (size_ounces > 0),
    standard_pour_ounces NUMERIC(5, 1) NOT NULL CHECK (standard_pour_ounces > 0),
    membership_cost      NUMERIC(10, 2) NOT NULL CHECK (membership_cost >= 0),
    purchase_date        DATE          NOT NULL,
    renewal_date         DATE          NOT NULL,
    created_at           TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at           TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT mugs_standard_pour_fits CHECK (standard_pour_ounces <= size_ounces),
    CONSTRAINT mugs_renewal_after_purchase CHECK (renewal_date >= purchase_date),
    CONSTRAINT mugs_owner_venue_number_unique UNIQUE (owner_id, venue, mug_number)
);

CREATE TABLE fills
(
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    mug_id     BIGINT        NOT NULL REFERENCES mugs (id) ON DELETE CASCADE,
    owner_id   UUID          NOT NULL REFERENCES mug_owners (id) ON DELETE CASCADE,
    pour       TEXT          NOT NULL CHECK (pour IN ('FULL', 'HALF')),
    drink_name TEXT          NOT NULL CHECK (char_length(drink_name) BETWEEN 1 AND 80),
    style      TEXT          NOT NULL CHECK (style IN ('IPA', 'PALE_ALE', 'LAGER', 'PILSNER', 'AMBER', 'WHEAT',
                                                       'BELGIAN', 'SOUR', 'STOUT', 'PORTER', 'CIDER', 'SELTZER',
                                                       'OTHER')),
    price      NUMERIC(8, 2) NOT NULL CHECK (price >= 0),
    filled_on  DATE          NOT NULL,
    note       TEXT CHECK (char_length(note) <= 500),
    created_at TIMESTAMPTZ   NOT NULL DEFAULT now()
);

-- The unique constraint already indexes mugs by owner_id first.
CREATE INDEX idx_fills_mug_id_filled_on ON fills (mug_id, filled_on DESC);
CREATE INDEX idx_fills_owner_id ON fills (owner_id);

-- Supabase exposes the public schema through its Data API. Enabling row level security with no policies
-- blocks that path entirely; the API connects as the table owner, which RLS does not restrict.
ALTER TABLE mug_owners ENABLE ROW LEVEL SECURITY;
ALTER TABLE mugs ENABLE ROW LEVEL SECURITY;
ALTER TABLE fills ENABLE ROW LEVEL SECURITY;
