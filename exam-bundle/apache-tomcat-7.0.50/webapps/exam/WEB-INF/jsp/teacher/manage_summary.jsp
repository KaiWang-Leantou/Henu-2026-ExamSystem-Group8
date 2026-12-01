<%@ page language="java" contentType="text/html; charset=UTF-8"
    pageEncoding="UTF-8"%>
<%@ include file="header.jsp" %>

<div class="page-head">
  <div class="page-head__main">
    <h1 class="page-title">考试概况</h1>
    <p class="page-subtitle">实时查看学生登录与提交情况，点击数量可查看对应名单。</p>
  </div>
  <div class="page-actions">
    <a class="btn" href="teacher_manage_notify"><i class="icon-bell" aria-hidden="true"></i>通知管理</a>
    <a class="btn" href="teacher_manage_unlock"><i class="icon-lock" aria-hidden="true"></i>解除锁定</a>
  </div>
</div>

<div class="hero-strip">
  <div>
    <span class="hero-strip__label">当前考试</span>
    <h2 class="hero-strip__title"><s:property value="#application.exam" /></h2>
    <span class="hero-strip__meta">统计数据来自当前考试的学生名单、登录绑定与提交记录。</span>
  </div>
</div>

<div class="grid grid--stats">
  <div class="card stat-card">
    <div class="stat__top">
      <span class="stat__icon"><i class="icon-list" aria-hidden="true"></i></span>
    </div>
    <strong class="stat__value"><s:property value="total" /></strong>
    <span class="stat__label">应考学生</span>
    <span class="stat__hint">名单中的学生总数</span>
  </div>

  <a class="card stat-card" href="teacher_manage_showbind">
    <div class="stat__top">
      <span class="stat__icon"><i class="icon-ok" aria-hidden="true"></i></span>
      <span class="status status--success">已登录</span>
    </div>
    <strong class="stat__value"><s:property value="bound" /></strong>
    <span class="stat__label">已登录学生</span>
    <span class="stat__hint">点击查看已登录名单</span>
  </a>

  <a class="card stat-card" href="teacher_manage_showunbind">
    <div class="stat__top">
      <span class="stat__icon"><i class="icon-time" aria-hidden="true"></i></span>
      <span class="status status--warning">未登录</span>
    </div>
    <strong class="stat__value"><s:property value="total-bound" /></strong>
    <span class="stat__label">未登录学生</span>
    <span class="stat__hint">点击查看未登录名单</span>
  </a>

  <a class="card stat-card" href="teacher_manage_showsubmit">
    <div class="stat__top">
      <span class="stat__icon"><i class="icon-upload" aria-hidden="true"></i></span>
      <span class="status status--info">已提交</span>
    </div>
    <strong class="stat__value"><s:property value="submitted" /></strong>
    <span class="stat__label">已提交学生</span>
    <span class="stat__hint">已登录且至少提交过一次</span>
  </a>

  <a class="card stat-card" href="teacher_manage_showunsubmit">
    <div class="stat__top">
      <span class="stat__icon"><i class="icon-warning-sign" aria-hidden="true"></i></span>
      <span class="status status--danger">未提交</span>
    </div>
    <strong class="stat__value"><s:property value="bound-submitted" /></strong>
    <span class="stat__label">已登录未提交</span>
    <span class="stat__hint">请重点关注，及时提醒</span>
  </a>
</div>

<section class="card mt-2">
  <div class="card__head">
    <div>
      <h2 class="card__title">考中操作提示</h2>
      <p class="card__desc">考试进行中，可以随时处理以下情况。</p>
    </div>
  </div>
  <div class="grid grid--3">
    <div>
      <h3>学生换机</h3>
      <p class="text-muted">学生在其他计算机登录失败时，可在“解除锁定”中按学号、姓名或 IP 解除绑定。</p>
      <a class="btn btn-sm" href="teacher_manage_unlock">去解除锁定</a>
    </div>
    <div>
      <h3>补录学生</h3>
      <p class="text-muted">名单遗漏个别学生时，可在“学生信息”中手工添加，添加后即可登录。</p>
      <a class="btn btn-sm" href="teacher_manage_student">去管理学生</a>
    </div>
    <div>
      <h3>发布通知</h3>
      <p class="text-muted">通知会显示在学生考试页面，并每 3 秒自动刷新。</p>
      <a class="btn btn-sm" href="teacher_manage_notify">去发布通知</a>
    </div>
  </div>
</section>

<%@ include file="footer.jsp" %>
