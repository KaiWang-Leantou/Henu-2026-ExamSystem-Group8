<%@ page language="java" contentType="text/html; charset=UTF-8"
    pageEncoding="UTF-8"%>
<%@ include file="header.jsp" %>

<div class="page-head">
  <div class="page-head__main">
    <a class="back-link" href="teacher_manage_summary"><i class="icon-arrow-left" aria-hidden="true"></i>返回考试概况</a>
    <h1 class="page-title">已提交学生</h1>
    <p class="page-subtitle">已登录且至少提交过一次答案的学生。</p>
  </div>
  <div class="page-actions">
    <span class="count-badge"><s:property value="sublist == null ? 0 : sublist.size()" /> 人</span>
  </div>
</div>

<section class="card">
  <div class="card__head">
    <div>
      <h2 class="card__title">提交名单</h2>
      <p class="card__desc">显示学生的最后提交时间；多次提交以最后一次为准。</p>
    </div>
  </div>

  <s:if test="sublist != null && sublist.size() > 0">
    <div class="table-responsive table-responsive--scroll">
      <table class="table">
        <thead>
          <tr>
            <th>学号</th>
            <th>姓名</th>
            <th>提交时间</th>
          </tr>
        </thead>
        <tbody>
          <s:iterator value="sublist">
            <tr>
              <td class="cell-title"><s:property value="student.sno" /></td>
              <td><s:property value="student.sname" /></td>
              <td class="nowrap">
                <s:if test="stime != null"><s:date name="stime" format="yyyy-MM-dd HH:mm" /></s:if>
                <s:else>—</s:else>
              </td>
            </tr>
          </s:iterator>
        </tbody>
      </table>
    </div>
  </s:if>
  <s:else>
    <div class="empty-state">
      <i class="icon-upload" aria-hidden="true"></i>
      <span class="empty-state__title">还没有学生提交答案</span>
      学生上传答案后，这里会显示提交名单。
    </div>
  </s:else>
</section>

<%@ include file="footer.jsp" %>
