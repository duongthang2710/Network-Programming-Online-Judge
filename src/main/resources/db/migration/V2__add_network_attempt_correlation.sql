ALTER TABLE attempt
    ADD COLUMN transport_request_id VARCHAR(16);

CREATE UNIQUE INDEX uq_attempt_transport_request_id
    ON attempt (transport_request_id)
    WHERE transport_request_id IS NOT NULL;
