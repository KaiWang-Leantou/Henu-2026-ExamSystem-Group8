# backend · Spring Boot 后端

## 技术栈

- JDK 17 + Spring Boot 3.2
- MyBatis-Plus 3.5（MariaDB）
- 统一响应 `ApiResult<T>`，统一异常处理
- Session 认证（后续接入）

## 目录约定

```
com.henu.exam
├─ ExamApplication     启动类
├─ common/             统一响应、异常、IP 工具
├─ config/             MyBatis-Plus、IP 绑定配置、启动日志
├─ controller/         控制层（后续按域拆分）
├─ mapper/             MyBatis-Plus Mapper
└─ (后续) auth/ admin/ teacher/ student/ exam/ file/ notify/
```

## 本地运行

```bash
# 需要 JDK 17；Maven 未安装时可用 IDEA 自带的 Maven
mvn spring-boot:run

# 验证（时间应为北京时间，clientIp 应为你的 IPv4）
curl http://127.0.0.1:8080/api/ping
```

期望输出：

```json
{"code":0,"message":"ok","data":{"app":"exam-backend","time":"2026-12-08 18:30:00",
 "zone":"Asia/Shanghai","clientIp":"127.0.0.1","ipBindingEnabled":true,"ipBindingMode":"strict"}}
```

## 关键配置

| 配置 | 位置 | 说明 |
|---|---|---|
| 时区 | `application.yml` → `spring.jackson.time-zone` | 全系统北京时间 |
| IPv4 优先 | 启动参数 `-Djava.net.preferIPv4Stack=true` | 只监听 IPv4 |
| IP 绑定 | `exam.ip-binding.enabled` / `mode` | 演示时可切 `record-only` |

## 启动参数（IDEA 里加到 VM options）

```
-Duser.timezone=Asia/Shanghai -Djava.net.preferIPv4Stack=true
```
