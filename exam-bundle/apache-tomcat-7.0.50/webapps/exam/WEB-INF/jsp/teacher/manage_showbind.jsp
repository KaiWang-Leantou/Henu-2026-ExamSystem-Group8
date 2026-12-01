<%@ page language="java" contentType="text/html; charset=UTF-8"
    pageEncoding="UTF-8"%>
<%@ include file="header.jsp" %>

<div class="page-head">
  <div class="page-head__main">
    <a class="back-link" href="teacher_manage_summary"><i class="icon-arrow-left" aria-hidden="true"></i>返回考试概况</a>
    <h1 class="page-title">已登录学生</h1>
    <p class="page-subtitle">已与本次考试完成 IP 绑定、可以正常参加考试的学生。</p>
  </div>
  <div class="page-actions">
    <span class="count-badge"><s:property value="bindlist == null ? 0 : bindlist.size()" /> 人</span>
    <a class="btn" href="teacher_manage_unlock"><i class="icon-lock" aria-hidden="true"></i>解除锁定</a>
  </div>
</div>

<section class="card">
  <div class="card__head">
    <div>
      <h2 class="card__title">登录名单</h2>
      <p class="card__desc">同时显示学生当前绑定的计算机 IP 地址。</p>
    </div>
  </div>

  <s:if test="bindlist != null && bindlist.size() > 0">
    <div class="table-responsive table-responsive--scroll">
      <table class="table">
        <thead>
          <tr>
            <th>学号</th>
            <th>姓名</th>
            <th>班级</th>
            <th>IP 地址</th>
          </tr>
        </thead>
        <tbody>
          <s:iterator value="bindlist">
            <tr>
              <td class="cell-title"><s:property value="student.sno" /></td>
              <td><s:property value="student.sname" /></td>
              <td><s:property value="student.sclass" /></td>
              <td class="nowrap"><s:property value="ip" /></td>
            </tr>
          </s:iterator>
        </tbody>
      </table>
    </div>
  </s:if>
  <s:else>
    <div class="empty-state">
      <i class="icon-user" aria-hidden="true"></i>
      <span class="empty-state__title">还没有学生登录</span>
      考试开启后，学生使用学号和姓名登录，这里会实时显示登录名单。
    </div>
  </s:else>
</section>

<%@ include file="footer.jsp" %>
