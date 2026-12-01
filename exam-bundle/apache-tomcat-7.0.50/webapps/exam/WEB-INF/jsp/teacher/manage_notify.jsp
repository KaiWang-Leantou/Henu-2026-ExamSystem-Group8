<%@ page language="java" contentType="text/html; charset=UTF-8"
    pageEncoding="UTF-8"%>
<%@ include file="header.jsp" %>

<div class="page-head">
  <div class="page-head__main">
    <h1 class="page-title">通知管理</h1>
    <p class="page-subtitle">通知会显示在学生考试页面，并每 3 秒自动刷新。</p>
  </div>
  <div class="page-actions">
    <a class="btn" href="teacher_manage_summary"><i class="icon-align-justify" aria-hidden="true"></i>返回概况</a>
  </div>
</div>

<div class="grid grid--sidebar">
  <section class="card">
    <div class="card__head">
      <div>
        <h2 class="card__title">新增通知消息</h2>
        <p class="card__desc">建议简短明确，例如考试剩余时间、提交方式调整等。</p>
      </div>
    </div>

    <form action="teacher_manage_notify_add" method="post">
      <div class="field">
        <label for="notice">通知内容 <span class="req">*</span></label>
        <textarea id="notice" name="notice" required maxlength="500" rows="4"
                  placeholder="请输入要发送给考生的通知内容"></textarea>
        <span class="field__hint">最多 500 字；发布后学生页面会自动显示。</span>
      </div>
      <div class="form-actions">
        <button type="submit" class="btn btn-primary"><i class="icon-plus icon-white" aria-hidden="true"></i>发布通知</button>
      </div>
    </form>
  </section>

  <section class="card">
    <div class="card__head">
      <div>
        <h2 class="card__title">已发布通知</h2>
        <p class="card__desc">删除后学生页面将不再显示该条通知。</p>
      </div>
      <s:if test="nlist != null && nlist.size() > 0">
        <span class="count-badge"><s:property value="nlist.size()" /> 条</span>
      </s:if>
    </div>

    <s:if test="nlist != null && nlist.size() > 0">
      <div class="table-responsive">
        <table class="table">
          <thead>
            <tr>
              <th>通知内容</th>
              <th class="text-right">操作</th>
            </tr>
          </thead>
          <tbody>
            <s:iterator value="nlist" status="s">
              <tr>
                <td class="notice-cell"><s:property /></td>
                <td class="text-right cell-actions">
                  <a class="btn btn-sm" href="teacher_manage_notify_del?nid=<s:property value="#s.getIndex()" />"
                     data-confirm="确定删除这条通知吗？删除后学生页面将不再显示。">
                    <i class="icon-trash" aria-hidden="true"></i>删除
                  </a>
                </td>
              </tr>
            </s:iterator>
          </tbody>
        </table>
      </div>
    </s:if>
    <s:else>
      <div class="empty-state">
        <i class="icon-bell" aria-hidden="true"></i>
        <span class="empty-state__title">还没有发布通知</span>
        考试过程中的重要提醒可以通过左侧表单发布。
      </div>
    </s:else>
  </section>
</div>

<%@ include file="footer.jsp" %>
