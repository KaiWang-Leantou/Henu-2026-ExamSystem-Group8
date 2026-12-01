<%@ page language="java" contentType="text/html; charset=UTF-8"
    pageEncoding="UTF-8"%>
<%@ include file="header.jsp" %>

<div class="page-head">
  <div class="page-head__main">
    <h1 class="page-title">教师工作台</h1>
    <p class="page-subtitle">欢迎，<s:property value="#session.teacher" />。请按考试阶段完成准备、监考与收尾工作。</p>
  </div>
  <div class="page-actions">
    <a class="btn btn-primary" href="teacher_exam_before"><i class="icon-plus icon-white" aria-hidden="true"></i>新建考试</a>
  </div>
</div>

<s:if test="#application.exam != null">
  <div class="hero-strip">
    <div>
      <span class="hero-strip__label">当前进行中的考试</span>
      <h2 class="hero-strip__title"><s:property value="#application.exam" /></h2>
      <span class="hero-strip__meta">考试期间请关注学生登录、提交与通知情况。</span>
    </div>
    <div class="hero-strip__actions">
      <a class="btn btn-sm" href="teacher_manage_summary"><i class="icon-align-justify" aria-hidden="true"></i>考试概况</a>
      <a class="btn btn-sm" href="teacher_manage_unlock"><i class="icon-lock" aria-hidden="true"></i>解除锁定</a>
      <a class="btn btn-sm" href="teacher_manage_notify"><i class="icon-bell" aria-hidden="true"></i>发布通知</a>
    </div>
  </div>
</s:if>
<s:else>
  <div class="alert alert--info">
    <span class="alert__title">当前没有进行中的考试</span>
    可以先在“考前操作”中新建考试、上传试卷并导入学生名单；开启考试后，学生端即可登录。
  </div>
</s:else>

<div class="grid grid--3">
  <section class="card">
    <span class="card__icon"><i class="icon-cog" aria-hidden="true"></i></span>
    <h2 class="card__title">考前准备</h2>
    <p class="card__desc">创建考试、上传试卷、维护参加考试的学生名单。</p>
    <ul class="card__list">
      <li>指定考试名称、考试时间与自动开始</li>
      <li>上传或更新试卷文件</li>
      <li>单个添加或批量导入学生名单</li>
    </ul>
    <a class="card__more" href="teacher_exam_before">进入考前操作 <i class="icon-arrow-right" aria-hidden="true"></i></a>
  </section>

  <section class="card">
    <span class="card__icon"><i class="icon-time" aria-hidden="true"></i></span>
    <h2 class="card__title">考中管理</h2>
    <p class="card__desc">查看登录与提交情况，处理学生换机、发布通知。</p>
    <ul class="card__list">
      <li>统计应考、已登录、已提交人数</li>
      <li>按学号、姓名或 IP 解除登录锁定</li>
      <li>向所有考生发布考试通知</li>
    </ul>
    <a class="card__more" href="teacher_manage_summary">进入考中管理 <i class="icon-arrow-right" aria-hidden="true"></i></a>
  </section>

  <section class="card">
    <span class="card__icon"><i class="icon-check" aria-hidden="true"></i></span>
    <h2 class="card__title">考后处理</h2>
    <p class="card__desc">结束考试、打包下载答卷、导出提交记录与清理数据。</p>
    <ul class="card__list">
      <li>主考教师可结束本场考试</li>
      <li>打包下载学生提交文件</li>
      <li>导出提交信息，按配置清理或删除考试</li>
    </ul>
    <a class="card__more" href="teacher_exam_after">进入考后处理 <i class="icon-arrow-right" aria-hidden="true"></i></a>
  </section>
</div>

<%@ include file="footer.jsp" %>
