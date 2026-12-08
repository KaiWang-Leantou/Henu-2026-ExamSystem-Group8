-- ============================================================
--  上机考试管理系统 · 表结构（MariaDB / MySQL 5.7+）
--
--  本文件不含 CREATE DATABASE / USE，库名由命令行指定：
--      正式环境： mysql -uexam -p exam       < 01-schema.sql
--      本地联调： mysql -uexam -p exam_refactor < 01-schema.sql
--  ⚠️ 不要对旧系统已有的 exam 库直接执行（旧表同名不同结构，会被 IF NOT EXISTS 跳过）
-- ============================================================

-- 1. 教师（管理员复用同一张表）
CREATE TABLE IF NOT EXISTS teacher (
  id               BIGINT       NOT NULL AUTO_INCREMENT,
  tname            VARCHAR(50)  NOT NULL COMMENT '登录名',
  tpass            VARCHAR(100) NOT NULL COMMENT 'BCrypt；兼容期为 40 位 SHA1',
  tfullname        VARCHAR(50)  DEFAULT NULL COMMENT '姓名',
  is_admin         TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '1=管理员',
  must_change_pass TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '首次登录强制改口令',
  created_at       DATETIME     NOT NULL,
  updated_at       DATETIME     DEFAULT NULL,
  deleted_at       DATETIME     DEFAULT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_teacher_tname (tname)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='教师与管理员';

-- 2. 考试
CREATE TABLE IF NOT EXISTS exam (
  id             BIGINT       NOT NULL AUTO_INCREMENT,
  teacher_id     BIGINT       NOT NULL,
  title          VARCHAR(200) NOT NULL,
  mode           VARCHAR(16)  NOT NULL COMMENT 'ONLINE | FILE | HYBRID',
  status         VARCHAR(16)  NOT NULL COMMENT 'DRAFT/READY/RUNNING/FINISHED/GRADING/DONE/ARCHIVED',
  running_flag   BIGINT       DEFAULT NULL COMMENT '进行中时=本行 id，其余 NULL',
  start_time     DATETIME     NOT NULL,
  duration_min   INT          NOT NULL DEFAULT 120,
  auto_start     TINYINT(1)   NOT NULL DEFAULT 0,
  exam_pass      VARCHAR(16)  DEFAULT NULL COMMENT '考场口令',
  allow_upload   TINYINT(1)   NOT NULL DEFAULT 1,
  max_file_size  INT          NOT NULL DEFAULT 2097152,
  version        INT          NOT NULL DEFAULT 0,
  created_at     DATETIME     NOT NULL,
  updated_at     DATETIME     DEFAULT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_running (running_flag),
  KEY idx_teacher (teacher_id),
  KEY idx_status_time (status, start_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='考试';

-- 3. 考生名单与成绩汇总
CREATE TABLE IF NOT EXISTS exam_student (
  id           BIGINT       NOT NULL AUTO_INCREMENT,
  exam_id      BIGINT       NOT NULL,
  sno          VARCHAR(50)  NOT NULL COMMENT '学号',
  sname        VARCHAR(50)  NOT NULL COMMENT '姓名',
  sclass       VARCHAR(50)  DEFAULT NULL,
  seat_no      VARCHAR(20)  DEFAULT NULL,
  status       VARCHAR(16)  NOT NULL DEFAULT 'UNBOUND' COMMENT 'UNBOUND/LOGGED_IN/SUBMITTED',
  total_score  DECIMAL(6,2) DEFAULT NULL,
  submitted_at DATETIME     DEFAULT NULL,
  graded_at    DATETIME     DEFAULT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_exam_sno (exam_id, sno),
  KEY idx_exam_status (exam_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='考生与成绩';

-- 4. 题目
CREATE TABLE IF NOT EXISTS question (
  id           BIGINT       NOT NULL AUTO_INCREMENT,
  teacher_id   BIGINT       NOT NULL,
  exam_id      BIGINT       DEFAULT NULL COMMENT 'NULL=题库；非空=考试专属',
  qtype        VARCHAR(16)  NOT NULL COMMENT 'SINGLE/MULTIPLE/JUDGE/FILL/SHORT/ESSAY',
  stem         TEXT         NOT NULL,
  options_json TEXT         DEFAULT NULL COMMENT 'JSON 文本（MySQL 5.6 无 JSON 类型，用 TEXT 兼容）',
  answer_json  TEXT         DEFAULT NULL COMMENT 'JSON 文本',
  score        DECIMAL(5,2) NOT NULL DEFAULT 0,
  knowledge    VARCHAR(100) DEFAULT NULL,
  difficulty   TINYINT      DEFAULT NULL,
  created_at   DATETIME     NOT NULL,
  PRIMARY KEY (id),
  KEY idx_teacher (teacher_id),
  KEY idx_exam (exam_id),
  KEY idx_knowledge (knowledge)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='题目';

-- 5. 试卷组成
CREATE TABLE IF NOT EXISTS exam_question (
  id              BIGINT       NOT NULL AUTO_INCREMENT,
  exam_id         BIGINT       NOT NULL,
  question_id     BIGINT       NOT NULL,
  score           DECIMAL(5,2) NOT NULL,
  sort_order      INT          NOT NULL,
  shuffle_options TINYINT(1)   NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_exam_q (exam_id, question_id),
  KEY idx_exam_sort (exam_id, sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='试卷题目';

-- 6. 学生作答
CREATE TABLE IF NOT EXISTS answer (
  id           BIGINT   NOT NULL AUTO_INCREMENT,
  exam_id      BIGINT   NOT NULL,
  student_id   BIGINT   NOT NULL COMMENT 'exam_student.id',
  question_id  BIGINT   NOT NULL,
  content_json TEXT     DEFAULT NULL COMMENT 'JSON 文本',
  updated_at   DATETIME NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_answer (exam_id, student_id, question_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='作答';

-- 7. 逐题得分
CREATE TABLE IF NOT EXISTS score (
  id          BIGINT       NOT NULL AUTO_INCREMENT,
  exam_id     BIGINT       NOT NULL,
  student_id  BIGINT       NOT NULL,
  question_id BIGINT       NOT NULL,
  score       DECIMAL(5,2) NOT NULL,
  graded_by   BIGINT       DEFAULT NULL COMMENT 'NULL=自动',
  graded_at   DATETIME     NOT NULL,
  comment     VARCHAR(500) DEFAULT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_score (exam_id, student_id, question_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='得分';

-- 8. IP 绑定
CREATE TABLE IF NOT EXISTS binding (
  id         BIGINT       NOT NULL AUTO_INCREMENT,
  exam_id    BIGINT       NOT NULL,
  student_id BIGINT       NOT NULL,
  ip         VARCHAR(64)  NOT NULL,
  user_agent VARCHAR(255) DEFAULT NULL,
  first_at   DATETIME     NOT NULL,
  last_at    DATETIME     NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_bind_student (exam_id, student_id),
  UNIQUE KEY uk_bind_ip (exam_id, ip)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='IP 绑定';

-- 9. 文件
CREATE TABLE IF NOT EXISTS file_asset (
  id          BIGINT       NOT NULL AUTO_INCREMENT,
  exam_id     BIGINT       NOT NULL,
  student_id  BIGINT       DEFAULT NULL,
  question_id BIGINT       DEFAULT NULL,
  kind        VARCHAR(16)  NOT NULL COMMENT 'PAPER/ANSWER/ATTACH',
  orig_name   VARCHAR(255) NOT NULL,
  stored_path VARCHAR(500) NOT NULL,
  size_bytes  BIGINT       NOT NULL,
  sha256      CHAR(64)     DEFAULT NULL,
  uploaded_at DATETIME     NOT NULL,
  PRIMARY KEY (id),
  KEY idx_exam_kind (exam_id, kind),
  KEY idx_student (exam_id, student_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文件元数据';

-- 10. 通知
CREATE TABLE IF NOT EXISTS notice (
  id         BIGINT       NOT NULL AUTO_INCREMENT,
  exam_id    BIGINT       NOT NULL,
  content    VARCHAR(500) NOT NULL,
  created_by BIGINT       NOT NULL,
  created_at DATETIME     NOT NULL,
  PRIMARY KEY (id),
  KEY idx_exam_time (exam_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='通知';

-- 11. 系统配置
CREATE TABLE IF NOT EXISTS config (
  cfg_key    VARCHAR(64)  NOT NULL,
  cfg_value  VARCHAR(500) NOT NULL,
  updated_at DATETIME     NOT NULL,
  PRIMARY KEY (cfg_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统配置';

-- 12. 审计日志
CREATE TABLE IF NOT EXISTS audit_log (
  id         BIGINT        NOT NULL AUTO_INCREMENT,
  actor_id   BIGINT        DEFAULT NULL,
  actor_role VARCHAR(16)   DEFAULT NULL,
  action     VARCHAR(50)   NOT NULL,
  target     VARCHAR(200)  DEFAULT NULL,
  detail     VARCHAR(1000) DEFAULT NULL,
  ip         VARCHAR(64)   DEFAULT NULL,
  created_at DATETIME      NOT NULL,
  PRIMARY KEY (id),
  KEY idx_actor_time (actor_id, created_at),
  KEY idx_action_time (action, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='审计日志';

-- 初始系统配置
INSERT IGNORE INTO config (cfg_key, cfg_value, updated_at) VALUES
  ('ip.binding.enabled', 'true', NOW()),
  ('ip.binding.mode', 'strict', NOW()),
  ('grading.multi.mode', 'half', NOW()),
  ('exam.timegap.minutes', '15', NOW()),
  ('file.max.size', '2097152', NOW());
