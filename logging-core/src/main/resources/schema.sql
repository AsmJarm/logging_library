CREATE TABLE IF NOT EXISTS log_entries (
                                           id VARCHAR(36) PRIMARY KEY,
    timestamp BIGINT NOT NULL,
    rfc3161_timestamp VARCHAR(50),
    timestamp_token TEXT,
    level VARCHAR(20) NOT NULL,
    source VARCHAR(255) NOT NULL,
    message TEXT NOT NULL,
    previous_hash VARCHAR(64),
    content_hash VARCHAR(64) NOT NULL UNIQUE,

    --Colonnes Merkle
    merkle_proof TEXT,
    merkle_root VARCHAR(64),

    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    -- Indexes
    INDEX idx_source (source),
    INDEX idx_level (level),
    INDEX idx_timestamp (timestamp),
    INDEX idx_content_hash (content_hash),
    INDEX idx_merkle_root (merkle_root)
    );