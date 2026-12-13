-- Initialize batch_schema if using PostgreSQL
CREATE SCHEMA IF NOT EXISTS batch_schema;

SET search_path TO batch_schema;

-- 1. Datasource Registry (For Multi-DB routing)
CREATE TABLE IF NOT EXISTS batch_datasource_registry (
    id BIGSERIAL PRIMARY KEY,
    ds_code VARCHAR(100) NOT NULL UNIQUE,
    ds_name VARCHAR(200) NOT NULL,
    jdbc_url TEXT NOT NULL,
    username VARCHAR(100) NOT NULL,
    password_encrypted TEXT NOT NULL,
    driver_class_name VARCHAR(200) DEFAULT 'org.postgresql.Driver',
    default_schema VARCHAR(100),
    max_pool_size INT DEFAULT 10,
    min_idle INT DEFAULT 2,
    connection_timeout_ms INT DEFAULT 20000,
    status VARCHAR(20) DEFAULT 'ACTIVE',
    description TEXT,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- 2. Job Definitions (QUERY_JOB & BEAN_JOB)
CREATE TABLE IF NOT EXISTS batch_job_definition (
    id BIGSERIAL PRIMARY KEY,
    job_code VARCHAR(100) NOT NULL UNIQUE,
    job_name VARCHAR(200) NOT NULL,
    job_type VARCHAR(20) NOT NULL, -- 'QUERY_JOB' or 'BEAN_JOB'
    
    -- Datasource & Schema Configuration (Multi-DB & Multi-Schema)
    datasource_mode VARCHAR(30) DEFAULT 'PRIMARY_DB', -- 'PRIMARY_DB', 'SAME_DB_DIFFERENT_SCHEMA', 'EXTERNAL_DB'
    target_schema VARCHAR(100), -- e.g. 'product_schema', 'order_schema', 'inventory_schema'
    target_datasource_id BIGINT REFERENCES batch_datasource_registry(id) ON DELETE SET NULL,
    
    -- Query Job Configuration & Data Transparency
    raw_query_sql TEXT,               -- Unprocessed query with ?1, ?2 placeholders
    query_parameters_input TEXT,      -- Raw input values sent by user (stored as JSON)
    processed_query_sql TEXT,         -- Final compiled SQL produced by QueryCreatorEngine
    query_sql TEXT,                   -- Synced alias
    is_verified BOOLEAN DEFAULT FALSE,-- Dry-run verification flag
    verification_details TEXT,        -- Execution plan or verification log
    
    query_type VARCHAR(30) DEFAULT 'BATCH_UPDATE', -- 'BATCH_UPDATE', 'SELECT_EXPORT', 'DATA_TRANSFER'
    target_write_table VARCHAR(150),
    chunk_size INT DEFAULT 500,
    
    -- Bean Job Configuration
    execution_mode VARCHAR(30) DEFAULT 'REMOTE_HTTP', -- 'INTERNAL', 'REMOTE_HTTP'
    bean_name VARCHAR(100),
    method_name VARCHAR(100),
    target_endpoint TEXT,
    http_method VARCHAR(10) DEFAULT 'POST',
    
    -- Execution Controls
    retry_limit INT DEFAULT 3,
    timeout_seconds INT DEFAULT 300,
    status VARCHAR(20) DEFAULT 'ACTIVE',
    description TEXT,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- 3. Dynamic Job Scheduling
CREATE TABLE IF NOT EXISTS batch_job_schedule (
    id BIGSERIAL PRIMARY KEY,
    job_definition_id BIGINT NOT NULL REFERENCES batch_job_definition(id) ON DELETE CASCADE,
    cron_expression VARCHAR(100) NOT NULL,
    time_zone VARCHAR(50) DEFAULT 'UTC',
    is_enabled BOOLEAN DEFAULT TRUE,
    start_date TIMESTAMP WITH TIME ZONE,
    end_date TIMESTAMP WITH TIME ZONE,
    last_run_at TIMESTAMP WITH TIME ZONE,
    next_run_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- 4. Predefined Default Job Parameters
CREATE TABLE IF NOT EXISTS batch_job_parameter (
    id BIGSERIAL PRIMARY KEY,
    job_definition_id BIGINT NOT NULL REFERENCES batch_job_definition(id) ON DELETE CASCADE,
    param_key VARCHAR(100) NOT NULL,
    param_value TEXT,
    param_type VARCHAR(20) DEFAULT 'STRING',
    is_required BOOLEAN DEFAULT FALSE,
    description TEXT
);

-- 5. Execution History & Audit Trail
CREATE TABLE IF NOT EXISTS batch_job_execution (
    id BIGSERIAL PRIMARY KEY,
    execution_id VARCHAR(64) NOT NULL UNIQUE,
    job_definition_id BIGINT NOT NULL REFERENCES batch_job_definition(id) ON DELETE CASCADE,
    trigger_type VARCHAR(20) NOT NULL,
    status VARCHAR(20) NOT NULL,
    start_time TIMESTAMP WITH TIME ZONE,
    end_time TIMESTAMP WITH TIME ZONE,
    duration_ms BIGINT,
    runtime_parameters TEXT,
    exit_code INT,
    exit_message TEXT,
    executed_by VARCHAR(100) DEFAULT 'SYSTEM',
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- 6. Step Execution Breakdown
CREATE TABLE IF NOT EXISTS batch_job_step_execution (
    id BIGSERIAL PRIMARY KEY,
    job_execution_id BIGINT NOT NULL REFERENCES batch_job_execution(id) ON DELETE CASCADE,
    step_name VARCHAR(150) NOT NULL,
    status VARCHAR(20) NOT NULL,
    read_count BIGINT DEFAULT 0,
    write_count BIGINT DEFAULT 0,
    filter_count BIGINT DEFAULT 0,
    skip_count BIGINT DEFAULT 0,
    start_time TIMESTAMP WITH TIME ZONE,
    end_time TIMESTAMP WITH TIME ZONE,
    error_details TEXT
);

-- Indexes for lightning fast queries from Frontend
CREATE INDEX IF NOT EXISTS idx_batch_job_code ON batch_job_definition(job_code);
CREATE INDEX IF NOT EXISTS idx_batch_job_type ON batch_job_definition(job_type);
CREATE INDEX IF NOT EXISTS idx_batch_exec_job_def ON batch_job_execution(job_definition_id);
CREATE INDEX IF NOT EXISTS idx_batch_exec_status ON batch_job_execution(status);
CREATE INDEX IF NOT EXISTS idx_batch_exec_created_at ON batch_job_execution(created_at DESC);
CREATE INDEX IF NOT EXISTS idx_batch_step_exec_id ON batch_job_step_execution(job_execution_id);
