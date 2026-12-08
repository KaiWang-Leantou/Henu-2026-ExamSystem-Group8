# 上机考试管理系统（Henu 2026 · 第八组）

河南大学 计算机与信息工程学院 · 创新项目实践

本仓库包含**新旧两套实现**，旧系统作为功能参照与演示兜底保留。

## 目录

| 目录 | 内容 | 状态 |
|---|---|---|
| `exam-bundle/` | 旧实现：Struts2 + JSP + Hibernate + MySQL 5.6（Windows 打包版） | 保留，可运行 |
| `deploy/` | 旧实现的 Linux 部署脚本 | 保留 |
| `backend/` | **新实现**：Spring Boot 3 + MyBatis-Plus + MariaDB | 开发中 |
| `frontend/` | **新实现**：Vite + Vue3 + TypeScript + Element Plus | 开发中 |
| `docs/` | 重构设计方案 | 已完成 v0.1 |

## 快速开始（新系统）

### 后端

```bash
cd backend
# 需要 JDK 17；Maven 未安装可用 IDEA 自带 Maven
mvn spring-boot:run
curl http://127.0.0.1:8080/api/ping
```

启动参数建议：

```
-Duser.timezone=Asia/Shanghai -Djava.net.preferIPv4Stack=true
```

### 前端

```bash
cd frontend
npm install
npm run dev      # http://127.0.0.1:5173
```

打开首页即可看到"前后端联通自检"，能读到服务器时间、时区、你的 IPv4，说明链路打通。

### 数据库

沿用旧库结构，新建库：

```bash
mysql -uroot -p < deploy/exam-mariadb.sql
```

## 分支约定

| 分支 | 用途 |
|---|---|
| `main` | 稳定可演示版本（旧系统） |
| `linux-deploy` | 旧系统的 Linux 部署脚本 |
| `refactor` | **新系统开发**，完成后合并回 `main` |

## 关键设计决策

完整内容见 [docs/重构设计方案.md](docs/重构设计方案.md)，摘要：

- 三种考试模式：`ONLINE` / `FILE` / `HYBRID`（兼容指导书的文件功能点）
- 全系统统一 `Asia/Shanghai` 时区
- 只监听 IPv4
- 学生 IP 严格 1 对 1 绑定，换 IP 须教师解锁；有开关可切 `record-only`
- Session 认证，口令 BCrypt（旧 SHA1 登录时惰性升级）
