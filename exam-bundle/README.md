# 上机考试系统（exam-bundle）

> ## 📌 开发约定（全体必读，优先级最高）
>
> **本项目所有文件统一使用 UTF-8 编码开发。**
>
> - `*.md` / `*.sql` / `*.ini` / `*.xml` / `*.jsp` / `*.java` / `*.css` / `*.js` —— **UTF-8**，换行 LF
> - `*.bat` / `*.cmd` —— **UTF-8**，换行 **CRLF**，且**内容只允许 ASCII 字符（英文）**
>
> 为什么 bat 要额外加一条"只用英文"：Windows 命令行按系统代码页（中文系统为 936）**逐字节**解析批处理文件。
> 如果 bat 里出现 UTF-8 中文，多字节字符会被拆错位置，把一行断成两半，典型症状是
> `'strap' 不是内部或外部命令`、脚本跳行、命令被吞掉。
> **只要 bat 内容全是 ASCII，UTF-8 与 ANSI 的字节完全相同，就不会有任何编码问题。**
>
> 确实需要给使用者看中文时：把中文写进 README / 帮助文档；
> 若某个带中文的文件必须在 Windows 命令行里运行，**再单独把它另存为 ANSI(GBK)** 分发，
> 但**不要**把 GBK 版本提交进仓库。详见第六节「文件编码约定」。

一套开箱即用的 Java EE 上机考试系统，所有依赖（JDK / Tomcat / MySQL）都打包在本目录内，
**不需要另外安装任何软件**，解压后按下面四步即可跑起来。

技术栈：`JSP + Struts2 2.3.16 + Spring 4.0.1 + Hibernate 4.3.1 + MySQL 5.6.16 + Tomcat 7.0.50 + JDK 1.7`

- MySQL 端口：**3306**
- Tomcat 端口：**8080**
- 访问地址：<http://localhost:8080/exam/>
- 管理员：**admin / 123456**

---

## 一、目录说明

```
exam-bundle/
├─ start.bat                    一键启动（MySQL + Tomcat）
├─ Java/jdk1.7.0_15/            自带 JDK（程序运行时用的就是它）
├─ apache-tomcat-7.0.50/        自带 Tomcat，应用部署在 webapps/exam/
│   └─ webapps/exam/            ★ 考试系统本体
│       ├─ index.jsp / WEB-INF/jsp/      页面（JSP 改完保存即生效）
│       ├─ WEB-INF/applicationContext.xml       ★ 数据库连接配置（真正生效的是这个）
│       ├─ WEB-INF/classes/              编译后的 Java 类 + Spring/Struts 配置
│       └─ WEB-INF/lib/                  36 个依赖 jar
└─ mysql-5.6.16-win32/          自带 MySQL（端口 3306）
    ├─ 1-init.bat               ① 生成数据目录
    ├─ 2-start.bat              ② 前台启动数据库（能看到错误）
    ├─ 3-createdb.bat           ③ 创建 exam 库与表
    ├─ xq-startup.bat           后台启动（被 start.bat 调用）
    ├─ xq-shutdown.bat          关闭数据库
    ├─ exam.sql                 建库脚本（表结构 + 默认账号）
    └─ my.ini                   配置（端口等，不含绝对路径）
```

> 脚本文件名全部使用英文（`init` / `start` / `createdb`），避免中文文件名在命令行、日志、
> Git 跨平台等场景下产生额外的编码麻烦。

---

## 二、首次运行（只需做一次）

> **前提：3306 端口必须空着。** 如果本机另装过 MySQL（比如 `D:\MYSQL` 的 `MySQL267` 服务），
> 必须先把那个服务停掉，否则本项目的 mysqld 会因为端口被占用而起不来。
> 详见第五节「环境说明与变更记录」。

| 步骤 | 操作 | 说明 |
|---|---|---|
| ① | 双击 `mysql-5.6.16-win32\1-init.bat` | 生成 `data` 目录（约 10 秒）。已有 data 时自动跳过 |
| ② | 双击 `mysql-5.6.16-win32\2-start.bat` | 启动数据库，**窗口不要关**（关了就等于停服） |
| ③ | 双击 `mysql-5.6.16-win32\3-createdb.bat` | 创建 `exam` 库、5 张表、默认管理员。只需成功一次 |
| ④ | 双击根目录 `start.bat` | 启动 Tomcat，浏览器打开 <http://localhost:8080/exam/> |

### 账号

| 用途 | 账号 / 密码 |
|---|---|
| 系统登录（管理员） | `admin` / `123456` |
| 应用连数据库 | `exam` / `123456` |
| 数据库 root | `root` / `123456` |

---

## 三、日常启动与关闭

| 操作 | 做法 |
|---|---|
| 启动全部 | 双击 `start.bat` |
| 单独启动数据库 | `mysql-5.6.16-win32\2-start.bat` |
| 单独启动 Tomcat | `apache-tomcat-7.0.50\bin\startup.bat` |
| 关闭数据库 | `mysql-5.6.16-win32\xq-shutdown.bat` |
| 关闭 Tomcat | `apache-tomcat-7.0.50\bin\shutdown.bat` |

### 端口一览

| 服务 | 端口 | 备注 |
|---|---|---|
| MySQL（本项目） | **3306** | MySQL 默认端口 |
| Tomcat HTTP | 8080 | 浏览器访问 |
| Tomcat shutdown | 8005 | 关服务器用 |
| Tomcat AJP | 8009 | 本项目未用 |

---

## 四、常见问题

**Q1：`2-start.bat` 一闪就没了 / 报 `Port 3306 in use`**
说明 3306 被别的 MySQL 占了。查一下：

```bat
netstat -ano | findstr :3306
sc query MySQL267
```

如果是系统里的 MySQL 服务，用**管理员**权限的 CMD 执行：

```bat
net stop MySQL267
sc config MySQL267 start= disabled
```

**Q2：启动报 `Can't connect to MySQL server on '127.0.0.1' (10061)`**
数据库没起来。确认 `2-start.bat` 的窗口还开着，且没报错。

**Q3：页面能开但登录报数据库错误**
按顺序排查：
1. 跑过 `3-createdb.bat` 吗？
2. `webapps\exam\WEB-INF\applicationContext.xml` 的端口是不是 3306？
3. 手动验证：`mysql-5.6.16-win32\bin\mysql.exe -h 127.0.0.1 -P3306 -uexam -p123456 -e "use exam; show tables;"`

**Q4：想改成别的端口**
必须**同时**改这 5 处，缺一不可：

| # | 文件 | 改什么 |
|---|---|---|
| 1 | `mysql-5.6.16-win32\my.ini` | `port=xxxx`（`[client]` 和 `[mysqld]` 各一处） |
| 2 | `mysql-5.6.16-win32\2-start.bat` | `--port=xxxx` |
| 3 | `mysql-5.6.16-win32\xq-startup.bat` | `--port=xxxx` |
| 4 | `mysql-5.6.16-win32\xq-shutdown.bat`、`3-createdb.bat` | `-Pxxxx` |
| 5 | `webapps\exam\WEB-INF\applicationContext.xml` | JDBC URL 里的端口 |

**Q5：初始化失败 / 想重新来过**
删掉 `mysql-5.6.16-win32\data` 整个目录，重新跑 `1-init.bat` → `2-start.bat` → `3-createdb.bat`。

**Q6：登录提示账号密码错误**
确认跑过 `3-createdb.bat`。默认管理员是 `admin` / `123456`，密码在库里存的是
`md5("123456") = e10adc3949ba59abbe56e057f20f883e`。

**Q7：双击 bat 后满屏 `'xxx' 不是内部或外部命令`（如 `'strap'`、乱码汉字）**
说明这个 bat 里被塞进了中文（或换行被改成了 LF）。cmd 按 936 代码页解析 UTF-8 中文时，
会把一个汉字拆成两半，导致一行被截断成两条命令。

修复：把文件恢复成仓库里的版本即可——

```bat
git checkout -- exam-bundle/mysql-5.6.16-win32
```

如果整个工作区都乱了：`git checkout -- .`（会丢弃本地改动，确认没有要保留的再执行）。

**根治办法（已在仓库里执行）**：bat 里**不写任何中文**，只保留英文提示。这样无论系统代码页
是多少、文件是 UTF-8 还是 ANSI，字节都完全一样，永远不会出这个问题。

**Q8：中文显示成乱码（如 `绠＄悊鍛?`）**
只有一种情况会出现：`3-createdb.bat` 查询数据库时打印中文。
命令行是 936 代码页，而 mysql 客户端按 UTF-8 输出，所以窗口里看着是乱码。
**数据库里存的是正确的 UTF-8**，用 Navicat / Workbench 查看完全正常。
建库脚本已经刻意不打印中文字段，正常情况下不会看到。

**Q9：启动时报路径相关错误**
项目**不要**放在含中文或空格的路径下，例如 `C:\Users\张三\Desktop\我的项目\`。
MySQL 5.6 是 32 位老版本，对中文路径的兼容性不好。建议放成：

```
D:\exam-bundle\        ← 全英文、无空格
```

---

## 五、环境说明与变更记录

### 2026-11-17 环境调整（重要）

为避免与项目自带 MySQL 抢 3306 端口，做了以下调整：

| 操作 | 命令（需管理员 CMD） | 结果 |
|---|---|---|
| 停止系统里的 MySQL 服务 | `net stop MySQL267` | 服务状态变为 Stopped |
| 取消开机自启 | `sc config MySQL267 start= demand` | 启动类型变为「手动」 |
| 项目端口统一为 3306 | 见 Q4 的 5 处清单 | 项目自带 MySQL 占用 3306 |

> 说明：`start= demand`（手动）只是不再开机自启，**仍可能被手动或某些软件拉起**。
> 如果想彻底禁止，用 `sc config MySQL267 start= disabled`（禁用）。
> 需要恢复原来的 MySQL 时：`sc config MySQL267 start= auto` 然后 `net start MySQL267`
> —— 但**必须先关掉本项目的 MySQL**，否则端口冲突。

### 2026-11-17 脚本编码整改

| 改动 | 原因 |
|---|---|
| 三个脚本改名为 `1-init.bat` / `2-start.bat` / `3-createdb.bat` | 统一英文文件名 |
| 全部 bat 的注释与提示文字改为英文 | 让 bat 内容成为纯 ASCII，彻底消除编码问题 |
| 去掉 bat 里的 `chcp` 切换 | 纯 ASCII 不需要切换代码页，少一个变量 |
| `timeout` 换成 `ping -n 5` | `timeout` 在输入被重定向时会直接报错退出，导致一键启动失败 |
| 新增 `.gitattributes` 规则 | 保证 bat 的 CRLF 换行在任何人机器上都一致 |

### 关于两个 applicationContext.xml

项目里有两个同名文件：

| 路径 | 是否生效 | 说明 |
|---|---|---|
| `WEB-INF\applicationContext.xml` | ✅ **生效** | `web.xml` 没指定 `contextConfigLocation`，Spring 默认加载这个。它包含 service 层的 bean（teacherManager 等） |
| `WEB-INF\classes\applicationContext.xml` | ❌ 不生效 | 缺少 service bean 的旧版本，历史遗留 |

**改数据库连接请改 `WEB-INF\applicationContext.xml`**，改错文件不会有任何效果。两个文件目前都保持 3306 一致，以防将来有变。

---

## 六、开发说明

### 关于源码

`webapps/exam/WEB-INF/classes/` 下 **只有编译好的 `.class`，没有 `.java` 源码**。所以：

- **改页面/文案/样式**：直接改 `WEB-INF/jsp/*.jsp` 或 `assets/`，Tomcat 会编译 JSP，**刷新即生效**。
- **加新功能**：自己写新的 `.java`，用项目自带 `Java\jdk1.7.0_15\bin\javac.exe` 编译到
  `WEB-INF\classes`，再在 `WEB-INF\classes\struts.xml` 里注册 Action。
- **改已有逻辑**：需要先拿到源码（找原作者要工程，或反编译那 42 个 class）。

编译示例（在 `exam-bundle` 目录下执行）：

```bat
set JAVA_HOME=%~dp0Java\jdk1.7.0_15
"%JAVA_HOME%\bin\javac" -encoding UTF-8 -source 1.7 -target 1.7 ^
  -cp "apache-tomcat-7.0.50\webapps\exam\WEB-INF\lib\*" ^
  -d "apache-tomcat-7.0.50\webapps\exam\WEB-INF\classes" ^
  src\xq\exam\action\MyNewAction.java
```

### 文件编码约定（踩过坑，务必遵守）

| 文件类型 | 编码 | 换行 | 额外要求 |
|---|---|---|---|
| `*.bat` / `*.cmd` | UTF-8 | **CRLF** | **内容只允许 ASCII（英文）**，不得出现中文 |
| `*.md` / `*.sql` / `*.ini` / `*.xml` / `*.jsp` / `*.java` | UTF-8（无 BOM） | LF | 无 |
| `*.jar` / `*.class` / `*.exe` / `*.dll` | 二进制 | —— | 不做任何转换 |

**几条禁忌**：

1. 不要往 bat 里写中文——这是上次事故的直接原因
2. 不要给文件加 BOM（`\ufeff`），会导致第一行命令失效
3. 不要用记事本编辑这些文件（会改编码、加 BOM、把 CRLF 变 LF）
4. 用 VS Code 打开时，右下角应显示 `UTF-8` 和 `CRLF`

### 前端界面（2026-12）

前端保持项目原有的 **Bootstrap 2.1 视觉风格**，没有引入 `theme.css`、`app.js`、Vue/Vite 或 npm 依赖。
本次只做必要的界面修复，不重做页面视觉：

- 登录页修复学生/教师/管理员三块面板同时显示的问题；小屏下登录卡片不再横向溢出。
- 教师端“退出”链接由 `admin_logout` 修正为 `teacher_logout`；修改口令弹窗改为 Bootstrap 2.1 的 `modal hide fade` 结构。
- 教师端考试时间隐藏字段改为 ISO `yyyy-MM-ddTHH:mm:ss` 提交，修复只保存日期、丢失时分的问题；日期选择器仍显示原来的 `yyyy-mm-dd hh:ii`。
- 教师端危险操作（结束考试、清理、删除、移除学生、删除通知、解锁）使用浏览器原生确认框。
- 教师端文件选择后显示文件名；考试时间未选择时提交会提示。
- 学生通知显示在页头下方，使用 Bootstrap `.alert`，仍由 `sj:div` 每 3 秒刷新 `student_notify.action`。
- `WEB-INF/incoming/` 已加入 `.gitignore`，避免提交试卷/答卷等运行时文件。

| 文件 | 说明 |
|---|---|
| `assets/css/exam.css` | 原 Bootstrap 页面样式 + 学生端补充；未引入新的设计系统 |
| `assets/js/legacy-ui.js` | 教师端确认框、文件名显示、考试时间必填校验；不改变页面视觉 |
| `WEB-INF/jsp/teacher/**` | 保持原 Bootstrap 结构与样式，仅应用上述修复 |
| `WEB-INF/jsp/student/**` | 保持原 Bootstrap 结构，通知移到页头下方 |
| `WEB-INF/jsp/loginpage.jsp` | 原登录卡片样式，修复面板同时显示与小屏溢出 |

开发约束：

- 只改 `WEB-INF/jsp/**`、`assets/css/**`、`assets/js/**` 和文档；
  **不要改** `WEB-INF/classes/**`、`struts.xml`、`web.xml`、`applicationContext.xml`、MySQL 脚本、bat。
- 保留所有 Struts action 名、表单字段名、`enctype`、GET/POST 方式和登录/IP 绑定规则。
- 页面不使用外部 CDN；图标沿用项目自带的 Glyphicons 雪碧图，离线可用。
- 目标浏览器为 Chrome / Edge 90+；不支持 IE。
- 详细修复说明与自测清单见 [`docs/frontend-ui.md`](docs/frontend-ui.md)。

修改界面后的最小自测：启动 `start.bat`，用 `admin / 123456` 登录，检查登录页面板切换、教师端考试表单/时间选择/退出链接、学生端下载/上传/通知，以及管理员端原有页面；同时确认浏览器控制台无 JS 错误。

### 关于版本管理

- `data/`（MySQL 数据目录）**不提交**，每人本地初始化生成；
- `WEB-INF/incoming/`（教师试卷、学生答卷等上传文件）**不提交**，属于运行时数据；
- `exam.sql`、6 个 bat、`my.ini` **必须提交**——这正是新人能一键跑起来的前提；
- `WEB-INF/classes` 与 `WEB-INF/lib` 已在 `.gitignore` 里做了例外，编译产物可以正常提交；
- `.gitattributes` 强制 `*.bat` 使用 CRLF 换行（**否则 cmd 解析批处理会错行，脚本直接跑不起来**）。

### 数据库表

| 表 | 用途 |
|---|---|
| `teacher` | 教师/管理员，`tadmin=1` 为管理员 |
| `exam` | 考试 |
| `student` | 考生 |
| `submit` | 交卷记录 |
| `binding` | 考生与考试绑定（含入场 IP） |

---

## 七、已知限制

- JDK 1.7 与 Tomcat 7.0.50 均已停止维护，**请勿部署到公网**，仅限内网/课堂使用。
- 自带 MySQL 是 32 位版本，单进程内存受限，不适合压测场景。
- 数据库使用 3306，与本机其他 MySQL 存在**端口互斥**：两边不能同时启动。
