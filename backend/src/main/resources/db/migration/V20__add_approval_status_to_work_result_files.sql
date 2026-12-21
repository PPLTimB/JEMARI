
ALTER TABLE work_result_files
ADD COLUMN approval_status VARCHAR(20) NOT NULL DEFAULT 'PENDING';
