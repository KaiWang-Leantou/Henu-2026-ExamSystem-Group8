-- ============================================================
--  创建应用连接账号（需 root 执行）
--  用法：sudo mysql < 02-init-user.sql
--  MariaDB 默认认证插件为 mysql_native_password，应用可直接连接。
-- ============================================================

CREATE USER IF NOT EXISTS 'exam'@'localhost' IDENTIFIED BY '123456';
CREATE USER IF NOT EXISTS 'exam'@'127.0.0.1' IDENTIFIED BY '123456';
GRANT ALL PRIVILEGES ON exam.* TO 'exam'@'localhost';
GRANT ALL PRIVILEGES ON exam.* TO 'exam'@'127.0.0.1';
FLUSH PRIVILEGES;

SELECT 'OK - user exam created' AS result;
