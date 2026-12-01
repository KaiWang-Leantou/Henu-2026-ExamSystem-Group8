<%@ page language="java" contentType="text/html; charset=UTF-8"
    pageEncoding="UTF-8"%>
<%@ taglib prefix="s" uri="/struts-tags"%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1.0">
<meta name="theme-color" content="#0f172a">
<title>上机考试系统 · 教师端</title>
<link rel="icon" type="image/svg+xml" href="assets/img/favicon.svg">
<link href="assets/css/bootstrap.css" rel="stylesheet">
<link href="assets/css/bootstrap-datetimepicker.css" rel="stylesheet">
<link href="assets/css/bootstrap-responsive.css" rel="stylesheet">
<link href="assets/css/theme.css" rel="stylesheet">
<link href="assets/css/exam.css" rel="stylesheet">
<noscript>
<style>
  .app-nav { display: flex !important; position: static; flex-direction: row; flex-wrap: wrap; background: transparent; padding: 0; box-shadow: none; }
  .app-nav__menu { display: block; position: static; margin-left: 14px; }
  .nav-toggle { display: none !important; }
</style>
</noscript>
</head>
<body class="role-teacher">
<a class="skip-link" href="#main">跳到主要内容</a>

<header class="app-header">
  <div class="app-header__inner">
    <a class="brand" href="teacher_main">
      <span class="brand__mark" aria-hidden="true">
        <svg viewBox="0 0 24 24"><path d="M4 17l5-9 3 5 2-3 5 7"/><circle cx="18" cy="5" r="2"/></svg>
      </span>
      <span class="brand__text">上机考试系统<span class="brand__sub">TEACHER CONSOLE</span></span>
    </a>

    <button class="nav-toggle" type="button" aria-expanded="false" aria-controls="primaryNav" aria-label="打开导航菜单">
      <i class="icon-align-justify icon-white" aria-hidden="true"></i>
    </button>

    <nav id="primaryNav" aria-label="教师导航">
      <ul class="app-nav">
        <li><a class="app-nav__link" href="teacher_main"><i class="icon-home icon-white" aria-hidden="true"></i>首页</a></li>
        <li><a class="app-nav__link" href="teacher_exam_before"><i class="icon-cog icon-white" aria-hidden="true"></i>考前操作</a></li>
        <li class="has-menu">
          <button class="app-nav__link has-menu__toggle" type="button" aria-expanded="false" aria-haspopup="true">
            <i class="icon-time icon-white" aria-hidden="true"></i>考中管理<span class="caret"></span>
          </button>
          <ul class="app-nav__menu">
            <li><a href="teacher_manage_summary"><i class="icon-align-justify" aria-hidden="true"></i>考试概况</a></li>
            <li><a href="teacher_manage_student"><i class="icon-list" aria-hidden="true"></i>学生信息</a></li>
            <li><a href="teacher_manage_unlock"><i class="icon-lock" aria-hidden="true"></i>解除锁定</a></li>
            <li><a href="teacher_manage_notify"><i class="icon-bell" aria-hidden="true"></i>通知管理</a></li>
          </ul>
        </li>
        <li><a class="app-nav__link" href="teacher_exam_after"><i class="icon-check icon-white" aria-hidden="true"></i>考后操作</a></li>
      </ul>
    </nav>

    <div class="app-user">
      <s:if test="#application.exam != null">
        <span class="exam-live" title="当前进行中的考试">
          <i class="icon-time" aria-hidden="true"></i><s:property value="#application.exam" />
        </span>
      </s:if>
      <span class="role-chip">教师</span>
      <span class="app-user__name"><s:property value="#session.teacher" /></span>
      <div class="user-menu">
        <button class="user-menu__button" type="button" aria-expanded="false" aria-haspopup="true">
          账户<span class="caret"></span>
        </button>
        <div class="user-menu__panel">
          <button class="user-menu__item" type="button" data-toggle="modal" data-target="#passwordModal">
            <i class="icon-pencil" aria-hidden="true"></i>修改口令
          </button>
          <a class="user-menu__item" href="teacher_logout"><i class="icon-share" aria-hidden="true"></i>退出登录</a>
        </div>
      </div>
    </div>
  </div>
</header>

<div class="modal hide fade" id="passwordModal" tabindex="-1" role="dialog" aria-labelledby="passwordModalLabel" aria-hidden="true">
  <div class="modal-header">
    <button type="button" class="close" data-dismiss="modal" aria-label="关闭">&times;</button>
    <h3 id="passwordModalLabel">修改口令</h3>
  </div>
  <div class="modal-body">
    <form action="teacher_passwd" method="post" data-password-form>
      <div class="field">
        <label for="teacherOldPass">原口令</label>
        <input type="password" id="teacherOldPass" name="oldpass" required autocomplete="current-password" placeholder="请输入原口令">
      </div>
      <div class="field">
        <label for="teacherNewPass1">新口令</label>
        <input type="password" id="teacherNewPass1" name="newpass1" required autocomplete="new-password" placeholder="请输入新口令">
      </div>
      <div class="field">
        <label for="teacherNewPass2">确认新口令</label>
        <input type="password" id="teacherNewPass2" name="newpass2" required autocomplete="new-password" placeholder="请再次输入新口令">
        <span class="field__error" data-password-error>两次输入的新口令不一致。</span>
      </div>
      <div class="form-actions">
        <button type="submit" class="btn btn-primary">保存修改</button>
        <button type="button" class="btn" data-dismiss="modal">取消</button>
      </div>
    </form>
  </div>
</div>

<main id="main" class="app-main">
