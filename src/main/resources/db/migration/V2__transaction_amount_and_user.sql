-- Preserve all existing BIGINT values and allow two decimal places.
ALTER TABLE transactions
    ALTER COLUMN amount TYPE NUMERIC(21, 2),
    ADD COLUMN user_id UUID REFERENCES users(id) ON DELETE RESTRICT;

CREATE INDEX ix_transactions_user_id ON transactions (user_id);
