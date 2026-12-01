# 前端界面修复说明

> 适用范围：`exam-bundle/apache-tomcat-7.0.50/webapps/exam/`
> 最后更新：2026-12
>
> 前端保持项目原有的 Bootstrap 2.1 视觉风格，没有引入主题、Vue/Vite 或 npm 依赖。
> 本文记录在原有界面上保留的功能修复，避免后续修改时把页面重新做成另一套风格。

## 1. 风格约束

- 教师端、学生端、登录页、管理员端继续使用 Bootstrap 2.1 原有的 `.exam-form`、`.exam-login`、`.exam-info`、`.exam-alert`、`.table`、`.btn`、`.row-fluid/.span*` 等类。
- 不引入 `theme.css`、卡片式设计系统、自定义字体、渐变或图标库；图标继续使用项目自带的 Glyphicons 雪碧图。
- 不修改 `WEB-INF/classes/**`、`struts.xml`、`web.xml`、`applicationContext.xml`、数据库脚本和 bat。
- 保留所有 Struts action 名、表单字段名、`enctype`、GET/POST 方式和登录/IP 绑定规则。
- 目标浏览器：Chrome / Edge 90+；不支持 IE。

## 2. 保留的修复

| 修复 | 涉及页面 | 说明 |
|---|---|---|
| 登录面板只显示一个 | `loginpage.jsp` | 学生/教师/管理员三块面板原来同时带 `active`，改为 Bootstrap 2.1 `nav-tabs` + 单个 `.tab-pane.active` |
| 登录页小屏适配 | `loginpage.jsp`、`exam.css` | 小屏下取消 `.vertical-center` 绝对定位，登录卡片最大宽度 320px，避免横向溢出 |
| 教师退出链接 | `teacher/header.jsp` | `admin_logout` → `teacher_logout` |
| 修改口令弹窗结构 | `teacher/header.jsp` | 改为 Bootstrap 2.1 的 `modal hide fade` + `modal-header/modal-body`，去掉 Bootstrap 3 的 `modal-dialog/modal-content` |
| 考试时间保留时分 | `teacher/exam_before.jsp`、`teacher/exam_modify.jsp`、`teacher/footer.jsp` | 日期选择器显示仍为 `yyyy-mm-dd hh:ii`，隐藏字段用 `linkFormat` 写 ISO `yyyy-MM-ddTHH:mm:ss`；Struts `DateConverter` 支持该格式 |
| 编辑页时间初始值 | `teacher/exam_modify.jsp` | 隐藏 `etime` 用 `<s:date ... format="yyyy-MM-dd'T'HH:mm:ss"/>` 初始化，未重新选择时间也不会丢时分 |
| 危险操作确认 | 教师端列表/通知/解锁页面 | 链接加 `data-confirm`，由 `legacy-ui.js` 调用浏览器原生 `confirm()`，不改变页面样式 |
| 文件名显示 | 教师端上传表单 | `legacy-ui.js` 在文件选择后显示文件名 |
| 考试时间必填提示 | 教师端日期表单 | `legacy-ui.js` 检测隐藏 `etime` 为空时提示，不改变页面结构 |
| 学生通知不遮挡操作 | `student/header.jsp`、`student/notify.jsp`、`student/footer.jsp` | 通知从固定底部改为页头下方 Bootstrap `.alert`，仍由 `sj:div` 每 3 秒请求 `student_notify.action` |
| 上传文件忽略 | `.gitignore` | `WEB-INF/incoming/` 是运行时试卷/答卷，不提交 |

## 3. 关键文件

| 文件 | 作用 |
|---|---|
| `assets/css/exam.css` | 原有 `.exam-form`、`.exam-desc`、`.exam-alert`、`.exam-info`、`.exam-login`、`.exam-notify` 等样式，以及学生端补充和登录页小屏适配 |
| `assets/js/legacy-ui.js` | 教师端轻量交互：`data-confirm` 原生确认、文件名显示、考试时间必填 |
| `WEB-INF/jsp/loginpage.jsp` | 原登录卡片样式；修复三面板同时显示 |
| `WEB-INF/jsp/teacher/**` | 原 Bootstrap 结构的教师端页面；仅应用退出链接、时间、确认等修复 |
| `WEB-INF/jsp/student/**` | 原 Bootstrap 结构的学生端页面；通知移到页头下方 |
| `WEB-INF/jsp/admin/**` | 保持原版，不在本次修复范围内 |

## 4. 数据与表单契约

以下 action/字段保持不变，修改页面时必须逐项核对：

- 登录：`student_login(sno,sname)`、`teacher_login(name,pass)`、`admin_login(name,pass)`。
- 教师考试：`teacher_exam_insert/update/upload/active/finish/zip/export/clear/delete`；
  字段包括 `id`、`ename`、`etime`、`eautostart`、`paper`。
- 教师学生：`teacher_student_insert/delete/upload`、`teacher_student`（`eid`、`pageSize`、`pageNo`）。
- 教师考中：`teacher_manage_student_insert/search`、`teacher_manage_binding_search/searchip/delete`、`teacher_manage_notify_add/del`。
- 学生：`student_exam_download/upload/listdir`、`student_notify`。
- 管理员：`admin_teacher_*`、`admin_exam_clear/delete`、`admin_config_update`、`admin_passwd`、`teacher_passwd`。
- 配置页隐藏字段 `__checkbox_candelete` 保留。

教师时间字段的提交值为 ISO `yyyy-MM-ddTHH:mm:ss`，不要把 `linkFormat` 去掉；否则会重新出现只保存日期、丢失时分的问题。

## 5. 自测清单

### 静态

- [ ] `git diff --check` 无空白错误。
- [ ] 改动文件为 UTF-8 无 BOM、LF。
- [ ] 未改动 `WEB-INF/classes`、`struts.xml`、`web.xml`、`applicationContext.xml`、SQL、bat。
- [ ] 原有 action/字段名没有变化。

### 运行

- [ ] 登录页只显示一个面板；学生、教师、管理员三个标签均可切换。
- [ ] 教师端“退出”调用 `teacher_logout`；修改口令弹窗可以打开和关闭。
- [ ] 新建考试选择时间后，数据库保存的 `etime` 包含时分。
- [ ] 编辑考试不重新选择时间直接提交，时分不丢失。
- [ ] 教师端结束考试/清理/删除/移除学生/删除通知/解锁会先弹出确认框。
- [ ] 学生端下载试卷、上传答案、查看提交、通知显示正常。
- [ ] 管理员端教师管理、考试清理、系统配置仍可正常使用。
- [ ] 浏览器控制台无 JS 错误，页面无 404 资源。
- [ ] 1440×900 与 390×844 下学生首页、登录页无横向溢出。

## 6. 已知限制

- 登录失败时教师/管理员 action 使用 redirect 回登录页，原来的 action error 可能不保留；这是后端原有行为，本次未改。
- 学生通知依赖 `struts2-jquery` 插件的 `sj:div`，轮询间隔固定 3 秒。
- 教师端页面仍是原 Bootstrap 桌面布局，未新增移动端折叠菜单；移动端只保证不发生严重横向溢出。
- 日期格式由现有 datetimepicker 插件决定，修改格式前必须同步验证 Struts 日期转换。
