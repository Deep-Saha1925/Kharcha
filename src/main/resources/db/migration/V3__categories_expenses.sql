CREATE TABLE categories (
    id         BIGSERIAL PRIMARY KEY,
    user_id    BIGINT REFERENCES users(id) ON DELETE CASCADE,  -- NULL = default category
    name       VARCHAR(50) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE UNIQUE INDEX uq_categories_owner_name
    ON categories (COALESCE(user_id, 0), lower(name));

INSERT INTO categories (user_id, name) VALUES
   (NULL, 'Food & Dining'), (NULL, 'Groceries'), (NULL, 'Transport'),
   (NULL, 'Shopping'), (NULL, 'Bills & Utilities'), (NULL, 'Entertainment'),
   (NULL, 'Health'), (NULL, 'Travel'), (NULL, 'Other');

CREATE TABLE expenses (
  id           BIGSERIAL PRIMARY KEY,
  user_id      BIGINT      NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  category_id  BIGINT      REFERENCES categories(id),
  amount_minor BIGINT      NOT NULL CHECK (amount_minor > 0),
  currency     VARCHAR(3)  NOT NULL DEFAULT 'INR',
  merchant     VARCHAR(120),
  description  VARCHAR(500),
  spent_at     TIMESTAMPTZ NOT NULL,
  source       VARCHAR(20) NOT NULL DEFAULT 'MANUAL',
  created_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at   TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_expenses_user_spent ON expenses (user_id, spent_at DESC);
CREATE INDEX idx_expenses_user_cat   ON expenses (user_id, category_id);