<%@ page language="java" contentType="text/html; charset=UTF-8"
    pageEncoding="UTF-8"%>
<%@ include file="header.jsp" %>

<div class="page-head">
  <div class="page-head__main">
    <a class="back-link" href="teacher_manage_summary"><i class="icon-arrow-left" aria-hidden="true"></i>返回考试概况</a>
    <h1 class="page-title">已登录未提交</h1>
    <p class="page-subtitle">已登录但尚未提交答案的学生，请及时提醒。</p>
  </div>
  <div class="page-actions">
    <span class="count-badge"><s:property value="bindlist == null ? 0 : bindlist.size()" /> 人</span>
    <a class="btn" href="teacher_manage_notify"><i class="icon-bell" aria-hidden="true"></i>发布通知</a>
  </div>
</div>

<section class="card">
  <div class="card__head">
    <div>
      <h2 class="card__title">未提交名单</h2>
      <p class="card__desc">显示已登录学生的绑定 IP，便于现场排查。</p>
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
      <i class="icon-ok" aria-hidden="true"></i>
      <span class="empty-state__title">没有待提醒的学生</span>
      已登录学生均已提交，或当前还没有学生登录。
    </div>
  </s:else>
</section>

<%@ include file="footer.jsp" %>
