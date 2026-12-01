<%@ page language="java" contentType="text/html; charset=UTF-8"
    pageEncoding="UTF-8"%>
<%@ taglib prefix="s" uri="/struts-tags"%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1.0">
<meta name="theme-color" content="#0f172a">
<title>上机考试系统 · 登录</title>
<link rel="icon" type="image/svg+xml" href="assets/img/favicon.svg">
<s:if test="#application.exam==null">
<meta http-equiv="refresh" content="60">
</s:if>
<link href="assets/css/bootstrap.css" rel="stylesheet">
<link href="assets/css/bootstrap-responsive.css" rel="stylesheet">
<link href="assets/css/theme.css" rel="stylesheet">
<link href="assets/css/exam.css" rel="stylesheet">
<noscript>
<style>
  .auth-pane { display: block !important; margin-bottom: 24px; }
  .auth-tabs { display: none; }
</style>
</noscript>
</head>
<body class="login-page-body">
<main class="login-page">
  <section class="login-hero" aria-label="系统介绍">
    <div class="login-hero__brand">
      <span class="brand__mark" aria-hidden="true">
        <svg viewBox="0 0 24 24"><path d="M4 17l5-9 3 5 2-3 5 7"/><circle cx="18" cy="5" r="2"/></svg>
      </span>
      <span class="brand__text">上机考试系统<span class="brand__sub">ONLINE EXAM SYSTEM</span></span>
    </div>

    <h1 class="login-hero__title">让上机考试<br>更专注、更可靠</h1>
    <p class="login-hero__desc">
      从名单导入、试卷下发到答案提交与考后归档，一套系统完成整场考试；
      学生登录与设备 IP 绑定，减少代交与误操作。
    </p>

    <ul class="login-hero__list">
      <li><i class="icon-ok icon-white" aria-hidden="true"></i>教师创建考试、导入名单、上传试卷、发布通知</li>
      <li><i class="icon-ok icon-white" aria-hidden="true"></i>学生下载试卷、上传答案、查看本人提交记录</li>
      <li><i class="icon-ok icon-white" aria-hidden="true"></i>管理员维护教师账号、清理考试、调整系统配置</li>
    </ul>

    <div class="login-hero__exam">
      <s:if test="#application.exam==null">
        <span class="login-hero__exam-label">当前考试</span>
        <strong>暂无进行中的考试</strong>
        <span>学生登录已暂停；教师与管理员仍可正常登录。页面每分钟自动检查一次。</span>
      </s:if>
      <s:else>
        <span class="login-hero__exam-label">当前考试</span>
        <strong><s:property value="#application.exam" /></strong>
        <span>学生请使用学号与姓名登录，登录后本机 IP 将与学号绑定。</span>
      </s:else>
    </div>

    <p class="login-hero__foot">河南大学计算机与信息工程学院 · 上机考试系统</p>
  </section>

  <section class="login-panel" aria-label="登录">
    <div class="auth-card">
      <header class="auth-card__head">
        <h2>登录</h2>
        <p>请选择身份并输入对应信息</p>
      </header>

      <s:actionerror />

      <div class="auth-tabs" role="tablist" aria-label="登录身份">
        <button class="auth-tab is-active" type="button" role="tab" id="tab-student"
                aria-selected="true" aria-controls="pane-student" tabindex="0">
          <i class="icon-user" aria-hidden="true"></i>学生
        </button>
        <button class="auth-tab" type="button" role="tab" id="tab-teacher"
                aria-selected="false" aria-controls="pane-teacher" tabindex="-1">
          <i class="icon-book" aria-hidden="true"></i>教师
        </button>
        <button class="auth-tab" type="button" role="tab" id="tab-admin"
                aria-selected="false" aria-controls="pane-admin" tabindex="-1">
          <i class="icon-wrench" aria-hidden="true"></i>管理员
        </button>
      </div>

      <div class="auth-panes">
        <div class="auth-pane is-active" id="pane-student" role="tabpanel" aria-labelledby="tab-student">
          <s:if test="#application.exam==null">
            <div class="alert alert--warning">
              <span class="alert__title">当前没有进行中的考试</span>
              考试开启后，学生才能使用学号和姓名登录。
            </div>
          </s:if>
          <s:else>
            <div class="login-exam-state">
              <i class="icon-info-sign" aria-hidden="true"></i>
              <span>当前考试：<strong><s:property value="#application.exam" /></strong>。请确认学号、姓名与名单一致。</span>
            </div>
          </s:else>

          <form class="login-form" action="student_login" method="post" data-once>
            <div class="field">
              <label for="sno">学号</label>
              <input type="text" id="sno" name="sno" required autocomplete="username"
                     inputmode="numeric" placeholder="请输入学号">
            </div>
            <div class="field">
              <label for="sname">姓名</label>
              <input type="text" id="sname" name="sname" required autocomplete="name"
                     placeholder="请输入姓名">
            </div>
            <s:if test="#application.exam!=null">
              <button type="submit" class="btn btn-primary btn-lg login-submit">登录考试</button>
            </s:if>
            <s:else>
              <button type="button" class="btn btn-primary btn-lg login-submit disabled"
                      aria-disabled="true">考试尚未开始</button>
            </s:else>
          </form>
          <p class="login-note">
            登录后本机 IP 将与学号绑定。如需更换计算机，请联系监考教师解除锁定。
          </p>
        </div>

        <div class="auth-pane" id="pane-teacher" role="tabpanel" aria-labelledby="tab-teacher">
          <form class="login-form" action="teacher_login" method="post" data-once>
            <div class="field">
              <label for="teacherName">用户名</label>
              <input type="text" id="teacherName" name="name" required autocomplete="username"
                     placeholder="请输入教师用户名">
            </div>
            <div class="field">
              <label for="teacherPass">口令</label>
              <div class="password-field">
                <input type="password" id="teacherPass" name="pass" required autocomplete="current-password"
                       placeholder="请输入口令">
                <button class="password-toggle" type="button" data-password-toggle
                        aria-label="显示口令" title="显示口令">
                  <i class="icon-eye-open" aria-hidden="true"></i>
                </button>
              </div>
            </div>
            <button type="submit" class="btn btn-primary btn-lg login-submit">登录教师端</button>
          </form>
          <p class="login-note">教师账号由管理员创建；忘记口令请联系系统管理员重置。</p>
        </div>

        <div class="auth-pane" id="pane-admin" role="tabpanel" aria-labelledby="tab-admin">
          <form class="login-form" action="admin_login" method="post" data-once>
            <div class="field">
              <label for="adminName">用户名</label>
              <input type="text" id="adminName" name="name" required autocomplete="username"
                     placeholder="请输入管理员用户名">
            </div>
            <div class="field">
              <label for="adminPass">口令</label>
              <div class="password-field">
                <input type="password" id="adminPass" name="pass" required autocomplete="current-password"
                       placeholder="请输入口令">
                <button class="password-toggle" type="button" data-password-toggle
                        aria-label="显示口令" title="显示口令">
                  <i class="icon-eye-open" aria-hidden="true"></i>
                </button>
              </div>
            </div>
            <button type="submit" class="btn btn-primary btn-lg login-submit">登录管理员端</button>
          </form>
          <p class="login-note">管理员负责教师账号、考试清理与系统配置，请谨慎操作。</p>
        </div>
      </div>

      <p class="login-help">上机考试系统 · 仅用于课程考试 · 建议使用 Chrome / Edge 浏览器</p>
    </div>
  </section>
</main>

<script src="assets/js/jquery.min.js"></script>
<script src="assets/js/bootstrap.min.js"></script>
<script src="assets/js/app.js"></script>
</body>
</html>
