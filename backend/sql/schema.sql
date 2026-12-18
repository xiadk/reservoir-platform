-- ============================================================
-- 深圳水库生物调查数据平台 — MySQL 8.0 生产建表脚本
-- 执行：mysql -uroot -p < sql/schema.sql
-- ============================================================
CREATE DATABASE IF NOT EXISTS reservoir
  DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE reservoir;

DROP TABLE IF EXISTS survey_record;
DROP TABLE IF EXISTS reservoir;
DROP TABLE IF EXISTS sys_user;

CREATE TABLE sys_user (
  id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  username    VARCHAR(64)  NOT NULL COMMENT '用户名',
  password    VARCHAR(100) NOT NULL COMMENT 'BCrypt 密码哈希',
  role        VARCHAR(20)  NOT NULL DEFAULT 'USER' COMMENT '角色：ADMIN/USER',
  enabled     TINYINT(1)   NOT NULL DEFAULT 1 COMMENT '是否启用',
  created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_username (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统用户';

CREATE TABLE reservoir (
  id          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
  code        VARCHAR(32) NOT NULL COMMENT '水库编码',
  name        VARCHAR(64) NOT NULL COMMENT '水库名称',
  basin       VARCHAR(64) DEFAULT NULL COMMENT '所属流域',
  district    VARCHAR(64) DEFAULT NULL COMMENT '行政区',
  created_at  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='水库主数据';

CREATE TABLE survey_record (
  id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  reservoir_id  BIGINT       NOT NULL COMMENT '水库ID',
  category      VARCHAR(32)  NOT NULL COMMENT '数据类别：phytoplankton/zooplankton/fish/water/littoral/buffer',
  sample_date   DATE         NOT NULL COMMENT '采样日期',
  year          INT          NOT NULL COMMENT '年份',
  period        VARCHAR(8)   NOT NULL COMMENT '水期：丰水期/枯水期',
  basin         VARCHAR(64)  DEFAULT NULL COMMENT '所属流域',
  site          VARCHAR(64)  DEFAULT NULL COMMENT '点位',
  seq_no        INT          DEFAULT NULL COMMENT '序号',
  payload_json  JSON         NOT NULL COMMENT '品类专有字段（结构由 category 决定）',
  created_by    BIGINT       DEFAULT NULL COMMENT '创建人',
  created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_res_cat_year_period (reservoir_id, category, year, period),
  KEY idx_sample_date (sample_date),
  CONSTRAINT fk_record_reservoir FOREIGN KEY (reservoir_id) REFERENCES reservoir(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='调查记录';

-- 注意：应用首次启动会创建默认管理员账号 admin，密码见启动日志。
-- 生产部署后请立即修改密码。
