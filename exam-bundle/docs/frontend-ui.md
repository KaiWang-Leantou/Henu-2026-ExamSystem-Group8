# 前端界面说明（前端 UI 规范）

> 适用范围：`exam-bundle/apache-tomcat-7.0.50/webapps/exam/`
> 最后更新：2026-12
>
> **当前进度**：登录页与教师端已完成本阶段重构；学生端、管理员端页面将在后续提交中继续完善。
> 未改版的页面仍使用原有 JSP 标记，等对应阶段提交后再统一切换到本规范。

## 1. 设计目标与边界

本系统的前端是 **JSP + Struts2 服务端渲染**，没有独立的 Vue/Vite 工程，也没有 REST/JSON 接口。
因此本次界面完善遵循以下边界：

- 只改视图层：`WEB-INF/jsp/**`、`assets/css/**`、`assets/js/**`、`assets/img/**`。
- 不改业务逻辑：`WEB-INF/classes/**`、`struts.xml`、`web.xml`、`applicationContext.xml`、数据库脚本、启动脚本。
- 不引入前端框架、构建工具或 npm 依赖；不联网加载字体、图标、CSS、JS。
- 保留所有 Struts action 地址、表单字段名、`enctype`、GET/POST 方式与登录/IP 绑定规则。
- 目标浏览器：Chrome / Edge 90+、Firefox 现代版；不支持 IE。

如果未来要做 Vue SPA，需要先新增后端 REST 接口、鉴权方式和前端工程，属于独立任务，不能与本分支的界面重构混做。

## 2. 文件结构

| 文件 | 作用 |
|---|---|
| `assets/css/bootstrap.css` | 项目自带的 Bootstrap 2.1.1，保留作为基础组件库 |
| `assets/css/bootstrap-responsive.css` | Bootstrap 2.1.1 响应式网格 |
| `assets/css/bootstrap-datetimepicker.css` | 考试时间选择器样式 |
| `assets/css/theme.css` | **统一设计系统**：颜色、排版、页头导航、卡片、表格、表单、按钮、状态、弹窗、通知、响应式 |
| `assets/css/exam.css` | 页面级补充：考试元信息、操作列、通知单元格、错误页操作区等 |
| `assets/js/app.js` | **统一交互**：导航高亮、移动端菜单、下拉、登录标签页、二次确认、口令校验、文件名显示、日期必填、防重复提交、通知面板显隐 |
| `assets/img/favicon.svg` | 站点图标（纯文本 SVG） |
| `WEB-INF/jsp/{admin,teacher,student}/header.jsp` | 三种角色的页头、导航、用户菜单、修改口令弹窗 |
| `WEB-INF/jsp/{admin,teacher,student}/footer.jsp` | 关闭主内容、页脚、脚本；学生端保留 3 秒通知轮询 |
| `WEB-INF/jsp/teacher/pagination.jsp` | 学生名单分页组件（被考试名单页复用两次） |

## 3. 设计 token

| 类别 | 变量/取值 |
|---|---|
| 主色 | `--primary: #2563eb`；悬停 `#1d4ed8` |
| 页头 | 深海军蓝渐变 `#0f172a → #1e293b` |
| 角色强调 | 教师 `#2563eb`、管理员 `#7c3aed`、学生 `#0d9488` |
| 背景/卡片 | `#f4f6fb` / `#ffffff` |
| 正文/次要文字 | `#0f172a` / `#64748b` |
| 边框 | `#e2e8f0`（强边框 `#cbd5e1`） |
| 状态色 | 成功 `#15803d`、警告 `#b45309`、危险 `#b91c1c`、信息 `#0369a1` |
| 字体 | `system-ui, -apple-system, "Segoe UI", "Microsoft YaHei", "PingFang SC", sans-serif` |
| 正文 | 15px / 1.65；页标题 26px；卡片标题 18px；表格 14px |
| 圆角 | 卡片 12px、按钮 8px、弹窗 14px |
| 内容宽度 | 最大 1200px，页头高 64px |
| 断点 | 1080px / 900px / 560px |

角色色通过 `body.role-teacher`、`body.role-admin`、`body.role-student` 设置 `--role` 与 `--role-soft`。

## 4. 组件用法

### 卡片与网格

```html
<div class="grid grid--3">
  <section class="card">
    <span class="card__icon"><i class="icon-cog"></i></span>
    <h2 class="card__title">标题</h2>
    <p class="card__desc">说明</p>
  </section>
</div>
```

常用网格：`grid--2`、`grid--3`、`grid--stats`、`grid--form`、`grid--form-3`、`grid--sidebar`。
移动端 900px 以下统一变为单列。

### 状态徽标

```html
<span class="status status--success"><span class="status__dot"></span>进行中</span>
<span class="status status--warning">未开始</span>
<span class="status status--danger">未提交</span>
<span class="status status--muted">已结束</span>
```

### 表格

```html
<div class="table-responsive">
  <table class="table">
    <thead><tr><th>名称</th><th class="text-right">操作</th></tr></thead>
    <tbody>
      <tr><td class="cell-title">示例</td><td class="text-right cell-actions">...</td></tr>
    </tbody>
  </table>
</div>
```

- 空数据用 `<tr><td colspan="N" class="empty">...</td></tr>`。
- 长名单加 `table-responsive--scroll`，表头会吸顶。
- 操作列用 `.cell-actions` 或 `.action-stack`。

### 表单

```html
<div class="field">
  <label for="sno">学号 <span class="req">*</span></label>
  <input type="text" id="sno" name="sno" required>
  <span class="field__hint">帮助文字</span>
  <span class="field__error">错误提示</span>
</div>
```

- 字段名、action 地址必须与后端 Struts 配置保持一致。
- 文件上传统一使用 `.file-field` 结构，`app.js` 会把选中文件名和大小写到 `.file-field__name`。
- 危险操作在链接/表单上加 `data-confirm="提示文字"`，由 `app.js` 弹出统一确认层；不要使用内联 `onclick`。
- 需要防重复提交的表单加 `data-once`。

### 考试时间选择器

保留原有 `#datetimepicker` + 隐藏 `etime` 机制：

```html
<div class="input-append date" id="datetimepicker" data-link-field="etime">
  <input class="input" id="etime-display" type="text" readonly>
  <span class="add-on"><i class="icon-th"></i></span>
</div>
<input type="hidden" id="etime" name="etime">
```

- `app.js` 在教师端页脚自动初始化，显示格式为 `yyyy-mm-dd hh:ii`（插件中 `hh` 为 24 小时制）。
- 隐藏字段写入 ISO 格式 `yyyy-MM-ddTHH:mm:ss`（`linkFormat`），因为 Struts 的 `DateConverter` 对 `java.util.Date` 支持该格式；只写 `yyyy-MM-dd HH:mm` 会丢失时间部分。
- 表单加 `data-date-form`，提交时若隐藏字段为空会被拦截并提示。
- 编辑页用 `<s:date name="exam.etime" format="yyyy-MM-dd'T'HH:mm:ss"/>` 初始化隐藏字段，用 `yyyy-MM-dd HH:mm` 初始化可见框。

### 登录页

- 三个身份面板用 `role="tablist"` / `role="tab"` / `role="tabpanel"`，`app.js` 保证同一时间只显示一个面板。
- 面板顺序：学生（默认）、教师、管理员。
- 保留字段：`student_login(sno,sname)`、`teacher_login(name,pass)`、`admin_login(name,pass)`。
- 无进行中考试时学生登录按钮禁用；教师/管理员不受影响。
- 无考试时页面每分钟自动刷新，用于等待考试开启。

### 学生通知

- `student/footer.jsp` 中的 `sj:div` 每 3 秒请求 `student_notify.action`。
- `student/notify.jsp` 只在有通知时输出 `.notice-panel`；`app.js` 会在内容为空时隐藏整个通知容器。
- 通知面板固定在右下角，移动端通栏显示。

## 5. 页面与 action 对照

| 角色 | 页面 | 主要 action |
|---|---|---|
| 公共 | `loginpage.jsp` | `teacher_login`、`admin_login`、`student_login` |
| 教师 | `teacher/main.jsp` | 工作台，无表单 |
| 教师 | `teacher/exam_before.jsp` | `teacher_exam_insert` |
| 教师 | `teacher/exam_modify.jsp` | `teacher_exam_update`、`teacher_exam_upload`、`teacher_student`、`teacher_exam_active` |
| 教师 | `teacher/exam_student.jsp` | `teacher_student_insert`、`teacher_student_delete`、`teacher_student_upload`、`teacher_student` |
| 教师 | `teacher/exam_after.jsp` | `teacher_exam_finish`、`teacher_exam_zip`、`teacher_exam_export`、`teacher_exam_clear`、`teacher_exam_delete` |
| 教师 | `teacher/manage_summary.jsp` | 统计跳转 |
| 教师 | `teacher/manage_student.jsp` | `teacher_manage_student_insert`、`teacher_manage_student_search` |
| 教师 | `teacher/manage_unlock.jsp` | `teacher_manage_binding_search`、`teacher_manage_binding_searchip`、`teacher_manage_binding_delete` |
| 教师 | `teacher/manage_notify.jsp` | `teacher_manage_notify_add`、`teacher_manage_notify_del` |
| 教师 | `teacher/manage_showbind.jsp` 等 4 个 | 只读列表 |
| 学生 | `student/main.jsp` | `student_exam_download`、`student_exam_upload` |
| 学生 | `student/listdir.jsp` | `student_exam_listdir`、`student_exam_upload` |
| 学生 | `student/notify.jsp` | `student_notify` |
| 管理员 | `admin/teacher.jsp` | `admin_teacher_insert`、`admin_teacher_delete` |
| 管理员 | `admin/teacher_modify.jsp` | `admin_teacher_update` |
| 管理员 | `admin/exam.jsp` | `admin_exam_clear`、`admin_exam_delete` |
| 管理员 | `admin/config.jsp` | `admin_config_update` |

修改页面时，务必逐项核对 action 名、字段名和隐藏字段（尤其是 `__checkbox_candelete`）。

## 6. 开发与提交约定

1. 只在功能分支开发，不直接提交 `main`；提交前先 `git status` 确认没有混入他人改动。
2. 所有文本文件使用 UTF-8（无 BOM）+ LF；`*.bat` 保持 ASCII + CRLF，前端改动不要碰 bat。
3. 不引入 CDN、外部字体、npm 依赖或构建步骤；所有资源放在 `assets/` 下。
4. 不提交截图、临时脚本、数据库 `data/`、日志。
5. 提交信息使用中文，按“公共层 → 登录/导航 → 教师端 → 学生端 → 管理员端 → 文档”拆分，保持原子性。
6. 修改后至少完成：`git diff --check`、JSP 编译/页面访问、登录三端、页面视觉检查。

## 7. 自测清单

### 静态

- [ ] `git diff --check` 无空白错误。
- [ ] 改动文件均为 UTF-8 无 BOM、LF。
- [ ] `git diff --name-only` 只包含 JSP/CSS/JS/SVG/docs/README，不含 `WEB-INF/classes`、`struts.xml`、bat。
- [ ] 原有 action/字段名没有被改名或遗漏。

### 运行

- [ ] 启动 MySQL 3306 与 Tomcat 8080，访问 `http://localhost:8080/exam/`。
- [ ] 学生、教师、管理员均可登录；登录页只显示一个面板。
- [ ] 教师端“退出登录”调用 `teacher_logout`，管理员端调用 `admin_logout`。
- [ ] 考前：新建考试、编辑、上传试卷、导入/添加学生、开启考试。
- [ ] 考中：概况数字、登录名单、未登录名单、提交名单、解锁、通知发布/删除。
- [ ] 考后：结束考试、下载答卷、导出记录、清理、删除（在允许时）。
- [ ] 学生端：下载试卷、上传答案、查看提交、通知 3 秒刷新。
- [ ] 管理员端：教师增删改、考试清理、系统配置保存。
- [ ] 删除/清理/结束考试/解锁等操作会先弹出确认框，取消不执行。
- [ ] 修改口令两次输入不一致会被前端拦截。
- [ ] 编辑考试不重新选择时间直接提交，`etime` 不会丢失。
- [ ] 1440×900、1366×768、390×844 下无页面横向溢出，表格只在自己的容器内滚动。
- [ ] 浏览器控制台无 JS 错误，网络面板无 404、无外部域名请求。

## 8. 已知限制

- 服务端登录失败时，教师/管理员 action 使用 redirect 回登录页，Struts 的 action error 可能不会保留；这是后端行为，本次未改后端。
- 学生通知依赖 `struts2-jquery` 插件的 `sj:div`，轮询间隔固定 3 秒。
- 日期选择器格式由现有插件决定，前后端应保持 `yyyy-MM-dd HH:mm`；修改格式前需同步验证 Struts 的日期转换。
- 页面为服务端渲染，刷新会重新请求数据；没有前端路由。
