CREATE TABLE api_rate_limit_bucket (
    bucket_key VARCHAR(160) NOT NULL,
    window_start BIGINT NOT NULL,
    request_count INTEGER NOT NULL CHECK (request_count > 0),
    PRIMARY KEY (bucket_key, window_start)
);

CREATE INDEX idx_api_rate_limit_bucket_window
    ON api_rate_limit_bucket (window_start);
