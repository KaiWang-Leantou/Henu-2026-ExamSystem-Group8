# backend · Spring Boot 后端

## 技术栈

- JDK 17 + Spring Boot 3.2
- MyBatis-Plus 3.5（MariaDB）
- Session 认证 + BCrypt（旧 SHA1 登录时惰性升级）
- 统一响应 `ApiResult<T>`、统一异常处理、登录拦截器

## 目录约定

```
com.henu.exam
├─ ExamApplication      启动类
├─ auth/                登录、改口令、口令升级（PasswordService）
├─ common/              统一响应、异常、IP 工具、会话键
├─ config/              MyBatis-Plus、拦截器、BCrypt、启动日志、初始化数据
├─ controller/          控制层
├─ entity/              实体（MyBatis-Plus 注解）
└─ mapper/              Mapper
```

## 一、建库（二选一）

### 正式环境（新库）

```bash
sudo mysql -e "CREATE DATABASE exam DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci"
sudo mysql < src/main/resources/db/02-init-user.sql          # 创建 exam/123456 账号
mysql -uexam -p123456 exam < src/main/resources/db/01-schema.sql
```

### 本地联调（不要动旧系统的 exam 库）

旧系统 `exam` 库里已有同名表但结构不同，必须用独立库名：

```bash
# 用旧系统的 root 口令登录（之前设为 123456）
mysql -uroot -p123456 -e "CREATE DATABASE IF NOT EXISTS exam_refactor DEFAULT CHARACTER SET utf8mb4"

# 注意：旧库里没有 exam 这个普通账号，本地直接用 root 建表
mysql -uroot -p123456 exam_refactor < src/main/resources/db/01-schema.sql
```

## 二、启动

```powershell
$env:JAVA_HOME = "C:\Program Files\Microsoft\jdk-17.0.11.9-hotspot"

# 本地联调：数据源指向 exam_refactor
$env:SPRING_DATASOURCE_URL = "jdbc:mariadb://127.0.0.1:3306/exam_refactor?useUnicode=true&characterEncoding=utf8"
$env:SPRING_DATASOURCE_USERNAME = "root"
$env:SPRING_DATASOURCE_PASSWORD = "123456"

.\mvnw.cmd spring-boot:run
```

首次启动会自动创建管理员并在日志里打印：

```
已创建初始管理员: admin / admin123
首次登录后请立即修改口令（must_change_pass=1）
```

## 三、接口自测

```bash
# 1. 健康检查（无需登录）
curl http://127.0.0.1:8080/api/ping

# 2. 管理员登录
curl -i -c cookie.txt -X POST http://127.0.0.1:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"role":"admin","name":"admin","password":"admin123"}'

# 3. 带会话查询当前用户
curl -b cookie.txt http://127.0.0.1:8080/api/auth/me

# 4. 未登录访问受保护接口 → 401
curl -i http://127.0.0.1:8080/api/auth/me
```

## 四、测试

```powershell
.\mvnw.cmd test        # 6 个单元测试：BCrypt 校验、SHA1 兼容、惰性升级
```

## 五、关键配置

| 配置 | 位置 | 说明 |
|---|---|---|
| 时区 | `application.yml` → `spring.jackson.time-zone` | 全系统北京时间 |
| IPv4 优先 | 启动参数 `-Djava.net.preferIPv4Stack=true` | 只监听 IPv4 |
| IP 绑定 | `exam.ip-binding.enabled` / `mode` | 演示时可切 `record-only` |
| 数据源 | 环境变量 `SPRING_DATASOURCE_URL` 等 | 便于本地/生产切换 |
