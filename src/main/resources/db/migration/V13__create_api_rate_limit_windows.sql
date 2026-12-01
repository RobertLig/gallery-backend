CREATE TABLE api_rate_limit_windows (
    bucket_key VARCHAR(64) PRIMARY KEY,
    hits INTEGER NOT NULL CHECK (hits > 0),
    expires_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_api_rate_limit_windows_expiry ON api_rate_limit_windows(expires_at);
