CREATE TABLE tokens (
    id UUID PRIMARY KEY,
    value VARCHAR(255) NOT NULL,
    user_id UUID NOT NULL REFERENCES users(id),
    expires_at TIMESTAMP NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT now()
);

CREATE UNIQUE INDEX tokens_value_idx ON tokens (value);
