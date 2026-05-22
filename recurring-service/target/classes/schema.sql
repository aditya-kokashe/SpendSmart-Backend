-- Create database if not exists
CREATE DATABASE IF NOT EXISTS spendsmart_recurring;
USE spendsmart_recurring;

-- Create recurring_rules table
CREATE TABLE IF NOT EXISTS recurring_rules (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_email VARCHAR(255) NOT NULL,
    rule_name VARCHAR(255) NOT NULL,
    target_type VARCHAR(50) NOT NULL,
    target_id BIGINT,
    frequency VARCHAR(20) NOT NULL,
    interval INT NOT NULL,
    start_date VARCHAR(20),
    end_date VARCHAR(20),
    is_active BOOLEAN DEFAULT TRUE,
    max_occurrences INT,
    current_occurrences INT DEFAULT 0,
    last_execution_date VARCHAR(20),
    next_execution_date VARCHAR(20),
    timezone VARCHAR(50) DEFAULT 'UTC',
    metadata TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_user_email (user_email),
    INDEX idx_target_type (target_type),
    INDEX idx_is_active (is_active),
    INDEX idx_next_execution (next_execution_date)
);

-- Create due_date_reminders table
CREATE TABLE IF NOT EXISTS due_date_reminders (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_email VARCHAR(255) NOT NULL,
    title VARCHAR(255) NOT NULL,
    message TEXT NOT NULL,
    target_type VARCHAR(50) NOT NULL,
    target_id BIGINT,
    due_date VARCHAR(20) NOT NULL,
    reminder_date VARCHAR(20) NOT NULL,
    reminder_time VARCHAR(10) NOT NULL,
    status VARCHAR(20) DEFAULT 'PENDING',
    reminder_type VARCHAR(20) DEFAULT 'EMAIL',
    reminder_days_before INT DEFAULT 3,
    is_recurring BOOLEAN DEFAULT FALSE,
    frequency VARCHAR(20),
    sent_count INT DEFAULT 0,
    last_sent_date VARCHAR(20),
    next_reminder_date VARCHAR(20),
    is_active BOOLEAN DEFAULT TRUE,
    metadata TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_user_email (user_email),
    INDEX idx_target_type (target_type),
    INDEX idx_status (status),
    INDEX idx_reminder_date (reminder_date),
    INDEX idx_is_active (is_active),
    INDEX idx_due_date (due_date)
);

-- Create recurring_schedule table
CREATE TABLE IF NOT EXISTS recurring_schedule (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    recurring_rule_id BIGINT NOT NULL,
    scheduled_date VARCHAR(20) NOT NULL,
    scheduled_time VARCHAR(10) NOT NULL,
    status VARCHAR(20) DEFAULT 'SCHEDULED',
    execution_date VARCHAR(20),
    execution_result VARCHAR(20),
    error_message TEXT,
    retry_count INT DEFAULT 0,
    max_retries INT DEFAULT 3,
    next_retry_date VARCHAR(20),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (recurring_rule_id) REFERENCES recurring_rules(id) ON DELETE CASCADE,
    INDEX idx_recurring_rule_id (recurring_rule_id),
    INDEX idx_scheduled_date (scheduled_date),
    INDEX idx_status (status),
    INDEX idx_next_retry (next_retry_date)
);

-- Insert sample data for testing
INSERT INTO recurring_rules (user_email, rule_name, target_type, target_id, frequency, interval, start_date, is_active, timezone) VALUES
('test@example.com', 'Monthly Rent Payment', 'EXPENSE', 1, 'MONTHLY', 1, '2024-01-01', TRUE, 'UTC'),
('test@example.com', 'Weekly Grocery Budget', 'BUDGET', 2, 'WEEKLY', 1, '2024-01-01', TRUE, 'UTC');

INSERT INTO due_date_reminders (user_email, title, message, target_type, target_id, due_date, reminder_date, reminder_time, reminder_type, is_active) VALUES
('test@example.com', 'Rent Payment Due', 'Your monthly rent payment of $1500 is due soon', 'EXPENSE', 1, '2024-02-01', '2024-01-29', '09:00:00', 'EMAIL', TRUE),
('test@example.com', 'Credit Card Payment', 'Your credit card bill is due in 3 days', 'PAYMENT', 3, '2024-02-15', '2024-02-12', '10:00:00', 'EMAIL', TRUE);
