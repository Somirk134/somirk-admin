CREATE TABLE IF NOT EXISTS sys_user_oauth (
  id CHAR(36) PRIMARY KEY,
  user_id CHAR(36) NOT NULL,
  provider VARCHAR(32) NOT NULL,
  open_id VARCHAR(128) NOT NULL,
  union_id VARCHAR(128) NULL,
  created_at TIMESTAMP NOT NULL,
  UNIQUE KEY uk_provider_open (provider, open_id)
);

CREATE TABLE IF NOT EXISTS sys_pay_order (
  id CHAR(36) PRIMARY KEY,
  order_no VARCHAR(64) NOT NULL,
  channel VARCHAR(16) NOT NULL,
  amount_fen INT NOT NULL,
  subject VARCHAR(128) NOT NULL,
  status VARCHAR(16) NOT NULL,
  provider_trade_no VARCHAR(64) NULL,
  notify_raw TEXT NULL,
  created_at TIMESTAMP NOT NULL,
  paid_at TIMESTAMP NULL,
  refund_at TIMESTAMP NULL,
  UNIQUE KEY uk_pay_order_no (order_no)
);

SET @col_exists := (
  SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_file' AND COLUMN_NAME = 'object_key'
);
SET @sql := IF(@col_exists = 0,
  'ALTER TABLE sys_file ADD COLUMN object_key VARCHAR(512) NULL',
  'SELECT 1');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
