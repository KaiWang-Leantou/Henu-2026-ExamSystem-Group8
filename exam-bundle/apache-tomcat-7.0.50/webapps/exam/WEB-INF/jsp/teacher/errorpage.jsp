<%@ page language="java" contentType="text/html; charset=UTF-8"
    pageEncoding="UTF-8"%>
<%@ include file="header.jsp" %>

<div class="page-head">
  <div class="page-head__main">
    <h1 class="page-title">操作未完成</h1>
    <p class="page-subtitle">请求没有成功执行，请根据下方提示处理。</p>
  </div>
</div>

<section class="card error-card">
  <div class="error-card__icon"><i class="icon-warning-sign" aria-hidden="true"></i></div>
  <h2>发生错误</h2>
  <p class="text-muted">请检查填写内容或当前考试状态，然后重试。</p>
  <s:actionerror />
  <div class="error-actions">
    <a class="btn btn-primary" href="teacher_main"><i class="icon-home icon-white" aria-hidden="true"></i>返回教师首页</a>
    <a class="btn" href="javascript:history.back()"><i class="icon-arrow-left" aria-hidden="true"></i>返回上一页</a>
  </div>
</section>

<%@ include file="footer.jsp" %>
