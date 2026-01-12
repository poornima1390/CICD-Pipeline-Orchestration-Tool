-- ===========================================
-- Table: pipeline_runs
-- ===========================================
CREATE TABLE IF NOT EXISTS pipeline_runs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    pipeline_name VARCHAR(255) NOT NULL,
    run_no INT NOT NULL,
    branch VARCHAR(255),
    commit VARCHAR(255),
    repo_url VARCHAR(255),
    status VARCHAR(50),
    message TEXT,
    started_at TIMESTAMP,
    completed_at TIMESTAMP
);

-- ===========================================
-- Table: job_runs
-- ===========================================
CREATE TABLE IF NOT EXISTS job_runs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    pipeline_run_id BIGINT NOT NULL REFERENCES pipeline_runs(id) ON DELETE CASCADE,
    pipeline VARCHAR(255) NOT NULL,
    stage VARCHAR(255) NOT NULL,
    job_name VARCHAR(255) NOT NULL,
    status VARCHAR(50) NOT NULL,
    logs TEXT,
    started_at TIMESTAMP,
    completed_at TIMESTAMP
);
