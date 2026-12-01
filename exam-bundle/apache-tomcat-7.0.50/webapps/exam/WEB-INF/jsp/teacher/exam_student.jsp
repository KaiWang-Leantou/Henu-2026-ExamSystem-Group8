<%@ page language="java" contentType="text/html; charset=UTF-8"
    pageEncoding="UTF-8"%>
<%@ include file="header.jsp" %>

<div class="page-head">
  <div class="page-head__main">
    <a class="back-link" href="teacher_exam_modify?id=<s:property value="eid" />"><i class="icon-arrow-left" aria-hidden="true"></i>返回编辑考试</a>
    <h1 class="page-title">学生名单</h1>
    <p class="page-subtitle">导入或维护参加本次考试的学生；只有名单中的学生才能登录考试。</p>
  </div>
  <div class="page-actions">
    <a class="btn" href="teacher_exam_modify?id=<s:property value="eid" />"><i class="icon-edit" aria-hidden="true"></i>编辑考试</a>
  </div>
</div>

<s:actionerror />

<div class="grid grid--2">
  <section class="card">
    <div class="card__head">
      <div>
        <h2 class="card__title">添加单个学生</h2>
        <p class="card__desc">用于补录个别学生，学号和姓名必填。</p>
      </div>
    </div>

    <form action="teacher_student_insert" method="post">
      <input type="hidden" name="eid" value="<s:property value="eid"/>">
      <div class="grid grid--form-3">
        <div class="field">
          <label for="sno">学号 <span class="req">*</span></label>
          <input type="text" id="sno" name="sno" required maxlength="50" placeholder="请输入学号">
        </div>
        <div class="field">
          <label for="sname">姓名 <span class="req">*</span></label>
          <input type="text" id="sname" name="sname" required maxlength="50" placeholder="请输入姓名">
        </div>
        <div class="field">
          <label for="sclass">班级</label>
          <input type="text" id="sclass" name="sclass" maxlength="50" placeholder="选填">
        </div>
      </div>
      <div class="form-actions">
        <button type="submit" class="btn btn-primary"><i class="icon-plus icon-white" aria-hidden="true"></i>添加学生</button>
      </div>
    </form>
  </section>

  <section class="card">
    <div class="card__head">
      <div>
        <h2 class="card__title">批量导入学生名单</h2>
        <p class="card__desc">支持 Excel 或 CSV 文件；请按系统约定的列顺序准备名单。</p>
      </div>
    </div>

    <form action="teacher_student_upload" enctype="multipart/form-data" method="post" data-once>
      <input type="hidden" name="eid" value="<s:property value="eid"/>">
      <div class="field">
        <label for="studentsFile">选择名单文件</label>
        <div class="file-field">
          <input class="file-field__input" type="file" id="studentsFile" name="students" required>
          <label class="file-field__label" for="studentsFile">
            <i class="icon-folder-open" aria-hidden="true"></i>选择文件
          </label>
          <span class="file-field__name">未选择文件</span>
        </div>
        <span class="field__hint">导入前请确认学号、姓名列正确；导入成功后名单会显示在下方表格。</span>
      </div>
      <div class="form-actions">
        <button type="submit" class="btn btn-primary"><i class="icon-upload icon-white" aria-hidden="true"></i>导入名单</button>
      </div>
    </form>
  </section>
</div>

<section class="card">
  <div class="card__head">
    <div>
      <h2 class="card__title">名单列表</h2>
      <p class="card__desc">第 <s:property value="pageNo" /> / <s:property value="pageCount" /> 页；删除后该学生将不能登录本次考试。</p>
    </div>
    <span class="count-badge">本页 <s:property value="slist == null ? 0 : slist.size()" /> 人</span>
  </div>

  <div class="toolbar">
    <form class="toolbar__group" action="teacher_student" method="post">
      <input type="hidden" name="eid" value="<s:property value="eid"/>">
      <label class="text-muted" for="pageSize">每页显示</label>
      <input class="input input--tiny" type="text" id="pageSize" name="pageSize"
             value="<s:property value="#session.pageSize" />" inputmode="numeric">
      <button type="submit" class="btn btn-sm">设置</button>
    </form>
    <%@ include file="pagination.jsp" %>
  </div>

  <div class="table-responsive table-responsive--scroll">
    <table class="table student-table">
      <thead>
        <tr>
          <th>学号</th>
          <th>姓名</th>
          <th>班级</th>
          <th class="text-right">操作</th>
        </tr>
      </thead>
      <tbody>
        <s:if test="slist == null || slist.size() == 0">
          <tr>
            <td colspan="4" class="empty">
              <i class="icon-user" aria-hidden="true"></i>
              当前名单为空，请使用上方表单添加或导入学生。
            </td>
          </tr>
        </s:if>
        <s:else>
          <s:iterator value="slist">
            <tr>
              <td class="cell-title"><s:property value="sno" /></td>
              <td><s:property value="sname" /></td>
              <td><s:property value="sclass" /></td>
              <td class="text-right cell-actions">
                <a class="btn btn-sm" href="teacher_student_delete?eid=<s:property value="eid"/>&amp;id=<s:property value="id" />"
                   data-confirm="确定从本次考试名单中删除该学生吗？删除后该学生将不能登录。">
                  <i class="icon-trash" aria-hidden="true"></i>删除
                </a>
              </td>
            </tr>
          </s:iterator>
        </s:else>
      </tbody>
    </table>
  </div>

  <div class="pager-row">
    <span class="text-muted">第 <s:property value="pageNo" /> / <s:property value="pageCount" /> 页</span>
    <%@ include file="pagination.jsp" %>
  </div>
</section>

<%@ include file="footer.jsp" %>
