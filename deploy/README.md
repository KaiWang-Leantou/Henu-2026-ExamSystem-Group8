# Linux 部署包（deploy）

> ## ⚠️ 重要：本目录部署的是**旧 Struts2 系统**，不是重构后的新系统
>
> | 你想部署什么 | 应该看哪里 |
> |---|---|
> | **新系统**（Spring Boot + Vue3，课程交付物） | [`docs/部署文档.md`](../docs/部署文档.md) |
> | 旧系统（Struts2 + JSP，仅作对比演示） | 就是本目录 |
>
> **两套系统使用同一个数据库名 `exam`，但表结构完全不同。**
> 先跑本目录的 `setup-db.sh`（建 5 张旧表）再跑新系统的
> `backend/src/main/resources/db/01-schema.sql`，会得到 **14 张表**，
> 其中 `teacher` / `exam` / `binding` 仍是旧结构，新系统启动后会报
> `Unknown column 'is_admin'`。
>
> 新系统的正确建库方式（12 张表）见部署文档 §5.6；
> 若已被污染，按 §5.6.1 删库重建。
>
> 本目录脚本会把应用账号 `exam` 的口令设为 `123456`，
> 并与新系统共用该账号——**不要在部署新系统的机器上执行本目录脚本**。

给 **Ubuntu 22.04 + AWS Learner Lab** 用的部署脚本与配置。

> Windows 本地开发仍然用 `exam-bundle/`（自带 JDK/Tomcat/MySQL，双击 bat 即可）。
> 这个目录只放 **Linux 服务器上需要的东西**，不复制那些 Windows 二进制。

---

## 一、这套脚本解决什么问题

`exam-bundle/` 里的三样东西只有一件能直接搬到 Linux：

| 组件 | 能直接用吗 | 说明 |
|---|---|---|
| Tomcat 7.0.50 | ✅ **能** | `bin/` 下有 9 个 `.sh`，本身就是 LF 换行 |
| `webapps/exam`（应用本体） | ✅ **能** | `.class`/`.jar`/`.jsp` 都是跨平台的 |
| JDK 1.7.0_15 | ❌ 不能 | Windows 版是 `.exe`/`.dll`，Linux 装 OpenJDK 8 代替 |
| MySQL 5.6.16-win32 | ❌ 不能 | Windows 原生二进制，Linux 用 MariaDB 代替 |
| `data/` 数据目录 | ❌ 不能 | InnoDB 数据文件与版本/平台绑定，必须重建 |

所以部署到 Linux 只需要：**装 JDK8 + MariaDB → 传 Tomcat 和 webapps → 建库 → 启动**。

---

## 二、文件说明

| 文件 | 作用 |
|---|---|
| `install.sh` | 安装 OpenJDK 8 + MariaDB + 常用工具，并校验 |
| `setup-db.sh` | 执行 `exam-mariadb.sql` 建库，并校验表数量 |
| `start.sh` | 启动 MariaDB + Tomcat，检测端口并打印访问地址 |
| `stop.sh` | **★ 先停 Tomcat 再停 MariaDB**，验证端口释放 |
| `exam-mariadb.sql` | MariaDB 版建库脚本（5 张表 + 应用账号 + 默认管理员） |

### 与 Windows 版的对应关系

| Windows（`exam-bundle/`） | Linux（`deploy/`） |
|---|---|
| `mysql-5.6.16-win32/1-init.bat` | 不需要（MariaDB 由 apt 装好，自动初始化） |
| `mysql-5.6.16-win32/2-start.bat` | `start.sh` 里的 `systemctl start mariadb` |
| `mysql-5.6.16-win32/3-createdb.bat` | `setup-db.sh` |
| `mysql-5.6.16-win32/exam.sql` | `exam-mariadb.sql` |
| `mysql-5.6.16-win32/xq-shutdown.bat` | `stop.sh` 里停 MariaDB 的部分 |
| `apache-tomcat-7.0.50/bin/startup.bat` | `apache-tomcat-7.0.50/bin/startup.sh` |
| `start.bat`（一键） | `start.sh` |
| —— | `stop.sh`（Windows 版没有统一入口，Linux 版补上了） |

---

## 三、部署步骤

### 前置条件

- 已经在 AWS Learner Lab 建好 EC2 实例（Ubuntu 22.04，t3.small）
- 能 SSH 登录（用户名 `ubuntu`）
- 安全组放行了 **22** 和 **8080**

### 第 1 步：把脚本传上去

用 WindTerm 的 SFTP 面板，或命令行：

```powershell
# 在 Windows 本地，exam-bundle 的同级目录执行
scp -i C:\Users\pinky\labsuser.pem -r deploy ubuntu@<公网IP>:~/
```

然后在服务器上：

```bash
cd ~/deploy
chmod +x *.sh
```

### 第 2 步：安装环境

```bash
bash install.sh
```

装完之后应该有：

```bash
java -version                    # 输出 openjdk version "1.8.0_xxx"
systemctl is-active mariadb      # 输出 active
```

### 第 3 步：上传 Tomcat 和应用

用 WindTerm 直接拖拽，或用 scp：

```powershell
# 传 Tomcat（29 MB，可从 exam-bundle 里直接拷）
scp -i C:\Users\pinky\labsuser.pem -r ^
    C:\Users\pinky\Desktop\2026Henu\Henu-project\exam-bundle\apache-tomcat-7.0.50 ^
    ubuntu@<公网IP>:~/
```

> **不需要**再单独传 `webapps/exam` —— 它就在上面这个 Tomcat 目录里。

传完在服务器上修正权限（**这一步不能漏**，否则 Tomcat 无法写上传文件）：

```bash
cd ~/apache-tomcat-7.0.50/bin
chmod +x *.sh
cd ~
chown -R ubuntu:ubuntu ~/apache-tomcat-7.0.50
```

### 第 4 步：改数据库连接（一般不用改）

检查 `~/apache-tomcat-7.0.50/webapps/exam/WEB-INF/applicationContext.xml`：

```xml
<value>jdbc:mysql://localhost:3306/exam?useUnicode=true&amp;characterEncoding=utf8</value>
<value>exam</value>
<value>123456</value>
```

默认就是对的（MariaDB 监听在 `127.0.0.1:3306`，账号 `exam/123456`）。

### 第 5 步：建库

```bash
cd ~/deploy
bash setup-db.sh
```

应该看到：

```
  exam 库中的表数量: 5 （期望 5）
  admin	1
```

### 第 6 步：启动

```bash
bash start.sh
```

会打印访问地址：

```
  公网访问: http://<公网IP>:8080/exam/
  管理员：admin / 123456
```

浏览器打开即可。

---

## 四、停止（★ 顺序很重要）

```bash
bash stop.sh
```

脚本会严格按这个顺序执行：

```
① 停 Tomcat → 验证 8080 释放
② 停 MariaDB → 验证 3306 释放
③ 汇总端口状态
④ 提示你接下来去「停止实例」+「End Lab」
```

> ### 为什么必须在停 EC2 之前跑这个脚本
>
> 直接「停止实例」等于**给服务器硬拔电源**。
> MariaDB 还有没写进磁盘的数据（Buffer Pool / redo log），
> 强断电会导致 InnoDB 崩溃恢复失败，轻则启动变慢，**重则表损坏**。
>
> 完整关机顺序见 `创新项目实践/AWS-Learner-Lab-起停手册.md`：
> ```
> bash stop.sh → exit → EC2 停止实例 → Learner Lab 点 End Lab
> ```

---

## 五、验证清单

| 检查项 | 命令 | 期望输出 |
|---|---|---|
| JDK | `java -version` | `1.8.0_xxx` |
| 数据库服务 | `systemctl is-active mariadb` | `active` |
| 表数量 | `sudo mysql -e "SHOW TABLES FROM exam;"` | 5 张表 |
| 应用账号 | `mysql -uexam -p123456 -e "SHOW TABLES FROM exam;"` | 5 张表 |
| 端口 | `ss -lnt \| grep -E '3306\|8080'` | 两个都在监听 |
| 首页 | `curl -I http://127.0.0.1:8080/exam/` | `HTTP/1.1 200` |

---

## 六、常见问题

**Q1：`install.sh` 报"没有 openjdk-8-jdk"**
说明系统是 Ubuntu 24.04 或更新版本，官方源已移除 JDK 8。两种办法：
- 换 **Ubuntu 22.04** 镜像（推荐，最省事）
- 手动装 Temurin 8：<https://adoptium.net/>，下载 tar.gz 解压后设 `JAVA_HOME`

**Q2：启动后 8080 不通，但 SSH 正常**
安全组没放行 8080。EC2 → 安全组 → 编辑入站规则 → 加 `TCP 8080 源 0.0.0.0/0`。

**Q3：页面能开但登录报数据库错误**
```bash
sudo systemctl status mariadb
sudo mysql -e "SHOW TABLES FROM exam;"
tail -50 ~/apache-tomcat-7.0.50/logs/catalina.out
```
最常见原因是 `applicationContext.xml` 里的账号密码和库里不一致。

**Q4：学生上传文件报权限错误**
```bash
chown -R ubuntu:ubuntu ~/apache-tomcat-7.0.50
```
上传目录在 `webapps/exam/WEB-INF/incoming/`，必须让运行 Tomcat 的用户可写。

**Q5：`./startup.sh: Permission denied` 或 `bad interpreter: /bin/bash^M`**
- 前者：`chmod +x *.sh`
- 后者：`.sh` 被转成了 CRLF（Windows 换行），在仓库根级 `.gitattributes` 已加 `*.sh text eol=lf` 保护；已经坏掉的话用
  `sed -i 's/\r$//' ~/apache-tomcat-7.0.50/bin/*.sh`

**Q6：中文乱码**
确认 `exam-mariadb.sql` 用 UTF-8 执行、`applicationContext.xml` 的 URL 带 `characterEncoding=utf8`。
Linux 的 locale 一般默认 UTF-8，不需要额外处理。

---

## 七、注意事项

1. **不要把 `data/`、`apache-tomcat-7.0.50/`、`Java/`、`mysql-5.6.16-win32/` 复制进本目录** ——
   这些都是几百 MB 的二进制，已经在 `exam-bundle/` 里了，再复制一份会让仓库体积翻倍。
2. 本目录所有脚本都是 **`LF` 换行**（由根级 `.gitattributes` 的 `*.sh text eol=lf` 保证）。
3. 脚本可重复执行：`install.sh` 幂等、`setup-db.sh` 用 `IF NOT EXISTS`/`INSERT IGNORE`。
