-- ============================================================
--  上机考试系统 · 建库脚本（Linux / MariaDB 版）
-- ------------------------------------------------------------
--  与 Windows 版 exam.sql 的区别：
--    1. 应用账号改用 CREATE USER IF NOT EXISTS（MariaDB 10.1+ 支持）
--    2. root 默认保留 unix_socket 认证，不用密码；如需密码认证，
--       把文件末尾那段 ALTER USER 的注释解开
--    3. 只用 ASCII 输出，避免命令行代码页问题
--
--  用法（在服务器上，deploy 目录内）：
--      sudo mysql < exam-mariadb.sql
--  或   sudo bash setup-db.sh
-- ============================================================

SET NAMES utf8;

CREATE DATABASE IF NOT EXISTS exam DEFAULT CHARACTER SET utf8;
USE exam;

-- ------------------------------------------------------------
-- 1. 教师表（教师与管理员共用，tadmin=1 即管理员）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS teacher (
  id        INT           NOT NULL AUTO_INCREMENT,
  tname     VARCHAR(50)   NOT NULL              COMMENT 'login name',
  tpass     VARCHAR(64)   NOT NULL              COMMENT 'password, 40-char lowercase SHA1',
  tfullname VARCHAR(50)   DEFAULT NULL          COMMENT 'real name',
  tadmin    TINYINT(1)    DEFAULT 0             COMMENT '1 = administrator',
  PRIMARY KEY (id),
  UNIQUE KEY uk_teacher_tname (tname)
) ENGINE=InnoDB DEFAULT CHARSET=utf8;

-- ------------------------------------------------------------
-- 2. 考试表
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS exam (
  id         INT          NOT NULL AUTO_INCREMENT,
  ecreator   INT          DEFAULT NULL          COMMENT 'teacher.id',
  ename      VARCHAR(255) DEFAULT NULL          COMMENT 'exam name',
  epaper     VARCHAR(255) DEFAULT NULL          COMMENT 'paper file name',
  etype      VARCHAR(50)  DEFAULT NULL          COMMENT 'exam type',
  etime      DATETIME     DEFAULT NULL          COMMENT 'exam time',
  eautostart TINYINT(1)   DEFAULT 0             COMMENT 'auto start',
  eactive    TINYINT(1)   DEFAULT 0             COMMENT 'in progress',
  efinish    TINYINT(1)   DEFAULT 0             COMMENT 'finished',
  earchived  TINYINT(1)   DEFAULT 0             COMMENT 'archived',
  ecleared   TINYINT(1)   DEFAULT 0             COMMENT 'cleared',
  PRIMARY KEY (id),
  KEY idx_exam_creator (ecreator)
) ENGINE=InnoDB DEFAULT CHARSET=utf8;

-- ------------------------------------------------------------
-- 3. 学生表（无密码，靠学号+姓名+IP 绑定登录）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS student (
  id     INT          NOT NULL AUTO_INCREMENT,
  sno    VARCHAR(50)  DEFAULT NULL              COMMENT 'student no',
  sname  VARCHAR(50)  DEFAULT NULL              COMMENT 'student name',
  sclass VARCHAR(50)  DEFAULT NULL              COMMENT 'class',
  eid    INT          DEFAULT NULL              COMMENT 'exam.id',
  PRIMARY KEY (id),
  KEY idx_student_eid (eid),
  KEY idx_student_sno (sno)
) ENGINE=InnoDB DEFAULT CHARSET=utf8;

-- ------------------------------------------------------------
-- 4. 交卷表（只记录最后一次提交时间）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS submit (
  id    INT      NOT NULL AUTO_INCREMENT,
  eid   INT      DEFAULT NULL,
  sid   INT      DEFAULT NULL,
  stime DATETIME DEFAULT NULL                   COMMENT 'last submit time',
  PRIMARY KEY (id),
  KEY idx_submit_eid (eid),
  KEY idx_submit_sid (sid)
) ENGINE=InnoDB DEFAULT CHARSET=utf8;

-- ------------------------------------------------------------
-- 5. 登录 IP 绑定表
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS binding (
  id  INT          NOT NULL AUTO_INCREMENT,
  eid INT          DEFAULT NULL,
  sid INT          DEFAULT NULL,
  ip  VARCHAR(64)  DEFAULT NULL                 COMMENT 'client ip',
  PRIMARY KEY (id),
  KEY idx_binding_eid (eid),
  KEY idx_binding_sid (sid)
) ENGINE=InnoDB DEFAULT CHARSET=utf8;

-- ------------------------------------------------------------
-- 6. 应用连接账号（对应 applicationContext.xml 的 exam / 123456）
--    MariaDB 的默认认证插件就是 mysql_native_password，
--    老驱动 mysql-connector-java-5.1.29 可以直接连。
-- ------------------------------------------------------------
CREATE USER IF NOT EXISTS 'exam'@'localhost' IDENTIFIED BY '123456';
CREATE USER IF NOT EXISTS 'exam'@'127.0.0.1' IDENTIFIED BY '123456';
GRANT ALL PRIVILEGES ON exam.* TO 'exam'@'localhost';
GRANT ALL PRIVILEGES ON exam.* TO 'exam'@'127.0.0.1';
FLUSH PRIVILEGES;

-- ------------------------------------------------------------
-- 7. 默认管理员：admin / 123456
--    程序用 DigestUtil.sha1() 校验，必须存 SHA1，不能存 MD5。
--    sha1("123456") = 7c4a8d09ca3762af61e59520943dc26494f8941b
-- ------------------------------------------------------------
INSERT IGNORE INTO teacher (tname, tpass, tfullname, tadmin)
VALUES ('admin', '7c4a8d09ca3762af61e59520943dc26494f8941b', 'Administrator', 1);

-- ------------------------------------------------------------
-- 8. root 密码（可选）
--    Ubuntu 的 MariaDB 默认让 root@localhost 走 unix_socket，
--    所以用 `sudo mysql` 就能进，不需要密码。
--    如果确实想让 root 也能用密码从 TCP 登录，解开下面两行：
-- ------------------------------------------------------------
-- ALTER USER 'root'@'localhost' IDENTIFIED VIA mysql_native_password USING PASSWORD('123456');
-- FLUSH PRIVILEGES;

-- ------------------------------------------------------------
-- 9. 自检输出（纯 ASCII，避免命令行乱码）
-- ------------------------------------------------------------
SELECT 'OK - database ready' AS result;
SELECT id, tname, tadmin, tpass FROM teacher;
SHOW TABLES;
