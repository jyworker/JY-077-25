CREATE SEQUENCE IF NOT EXISTS wallet_change_history_seq START WITH 1 INCREMENT BY 1;

CREATE TABLE wallet_change_history
(
    id            BIGINT                      NOT NULL,
    wallet_id     BIGINT                      NOT NULL,
    old_name      VARCHAR(50),
    new_name      VARCHAR(50),
    old_iban      VARCHAR(34),
    new_iban      VARCHAR(34),
    operated_by   BIGINT                      NOT NULL,
    source_ip     VARCHAR(45)                 NOT NULL,
    created_at    TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    hash_value    VARCHAR(64)                 NOT NULL,
    previous_hash VARCHAR(64),
    CONSTRAINT pk_wallet_change_history PRIMARY KEY (id)
);

CREATE INDEX wallet_change_history_wallet_id_idx ON wallet_change_history (wallet_id);
CREATE INDEX wallet_change_history_created_at_idx ON wallet_change_history (created_at);

ALTER TABLE wallet_change_history
    ADD CONSTRAINT FK_WALLET_CHANGE_HISTORY_ON_WALLET FOREIGN KEY (wallet_id) REFERENCES wallet (id);
