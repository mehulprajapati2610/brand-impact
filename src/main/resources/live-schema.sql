CREATE TABLE IF NOT EXISTS brand_oauth_client (
   principal VARCHAR(191) PRIMARY KEY,
   token_ciphertext TEXT NOT NULL
);
CREATE TABLE IF NOT EXISTS brand_channel (
   principal VARCHAR(191) PRIMARY KEY,
   channel_id VARCHAR(64) NOT NULL
);
CREATE TABLE IF NOT EXISTS brand_snapshot (
   principal VARCHAR(191) NOT NULL,
   observed_day DATE NOT NULL,
   synced_at VARCHAR(35) NOT NULL,
   report_json MEDIUMTEXT NOT NULL,
   PRIMARY KEY (principal, observed_day),
   CONSTRAINT fk_snapshot_channel FOREIGN KEY (principal) REFERENCES brand_channel(principal) ON DELETE CASCADE
);

