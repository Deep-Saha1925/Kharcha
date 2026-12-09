CREATE TABLE budgets (
     id          BIGSERIAL PRIMARY KEY,
     user_id     BIGINT      NOT NULL REFERENCES users(id) ON DELETE CASCADE,
     category_id BIGINT      REFERENCES categories(id),   -- NULL = overall budget
     limit_minor BIGINT      NOT NULL CHECK (limit_minor > 0),
     currency    VARCHAR(3)  NOT NULL DEFAULT 'INR',
     created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
     updated_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE UNIQUE INDEX uq_budgets_user_category
    ON budgets (user_id, COALESCE(category_id, 0));