<%@ page language="java" contentType="text/html; charset=UTF-8"
    pageEncoding="UTF-8"%>
<%@ include file="header.jsp" %>

<div class="page-head">
  <div class="page-head__main">
    <a class="back-link" href="teacher_manage_summary"><i class="icon-arrow-left" aria-hidden="true"></i>返回考试概况</a>
    <h1 class="page-title">未登录学生</h1>
    <p class="page-subtitle">名单中尚未完成登录的学生；请及时提醒学生检查设备与网络。</p>
  </div>
  <div class="page-actions">
    <span class="count-badge"><s:property value="stulist == null ? 0 : stulist.size()" /> 人</span>
  </div>
</div>

<section class="card">
  <div class="card__head">
    <div>
      <h2 class="card__title">未登录名单</h2>
      <p class="card__desc">数据来自本次考试的学生名单，按当前登录绑定情况筛选。</p>
    </div>
  </div>

  <s:if test="stulist != null && stulist.size() > 0">
    <div class="table-responsive table-responsive--scroll">
      <table class="table">
        <thead>
          <tr>
            <th>学号</th>
            <th>姓名</th>
            <th>班级</th>
          </tr>
        </thead>
        <tbody>
          <s:iterator value="stulist">
            <tr>
              <td class="cell-title"><s:property value="sno" /></td>
              <td><s:property value="sname" /></td>
              <td><s:property value="sclass" /></td>
            </tr>
          </s:iterator>
        </tbody>
      </table>
    </div>
  </s:if>
  <s:else>
    <div class="empty-state">
      <i class="icon-ok" aria-hidden="true"></i>
      <span class="empty-state__title">所有学生均已登录</span>
      当前没有未登录学生。
    </div>
  </s:else>
</section>

<%@ include file="footer.jsp" %>
