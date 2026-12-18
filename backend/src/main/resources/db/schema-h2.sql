-- H2 开发库建表脚本（MODE=MySQL 兼容语法）
DROP TABLE IF EXISTS survey_record;
DROP TABLE IF EXISTS reservoir;
DROP TABLE IF EXISTS sys_user;

CREATE TABLE sys_user (
  id           BIGINT AUTO_INCREMENT PRIMARY KEY,
  username     VARCHAR(64)  NOT NULL UNIQUE,
  password     VARCHAR(100) NOT NULL,
  role         VARCHAR(20)  NOT NULL DEFAULT 'USER',
  enabled      BOOLEAN      NOT NULL DEFAULT TRUE,
  created_at   TIMESTAMP    DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE reservoir (
  id           BIGINT AUTO_INCREMENT PRIMARY KEY,
  code         VARCHAR(32)  NOT NULL UNIQUE,
  name         VARCHAR(64)  NOT NULL,
  basin        VARCHAR(64),
  district     VARCHAR(64),
  created_at   TIMESTAMP    DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE survey_record (
  id            BIGINT AUTO_INCREMENT PRIMARY KEY,
  reservoir_id  BIGINT       NOT NULL,
  category      VARCHAR(32)  NOT NULL,
  sample_date   DATE         NOT NULL,
  year          INT          NOT NULL,
  period        VARCHAR(8)   NOT NULL,
  basin         VARCHAR(64),
  site          VARCHAR(64),
  seq_no        INT,
  payload_json  CLOB         NOT NULL,
  created_by    BIGINT,
  created_at    TIMESTAMP    DEFAULT CURRENT_TIMESTAMP,
  updated_at    TIMESTAMP    DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX idx_res_cat_year_period ON survey_record(reservoir_id, category, year, period);
CREATE INDEX idx_sample_date ON survey_record(sample_date);
