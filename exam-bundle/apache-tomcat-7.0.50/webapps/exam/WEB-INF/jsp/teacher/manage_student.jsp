<%@ page language="java" contentType="text/html; charset=UTF-8"
    pageEncoding="UTF-8"%>
<%@ include file="header.jsp" %>

<div class="page-head">
  <div class="page-head__main">
    <h1 class="page-title">学生信息</h1>
    <p class="page-subtitle">考试进行中可补录个别学生，或按条件查找已导入的学生。</p>
  </div>
  <div class="page-actions">
    <a class="btn" href="teacher_manage_summary"><i class="icon-align-justify" aria-hidden="true"></i>返回概况</a>
  </div>
</div>

<div class="grid grid--2">
  <section class="card">
    <div class="card__head">
      <div>
        <h2 class="card__title">添加单个学生</h2>
        <p class="card__desc">添加后该学生即可在本次考试中登录。</p>
      </div>
    </div>

    <form action="teacher_manage_student_insert" method="post">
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
        <h2 class="card__title">查找学生信息</h2>
        <p class="card__desc">可只填写其中一项或多项条件。</p>
      </div>
    </div>

    <form action="teacher_manage_student_search" method="post">
      <div class="grid grid--form-3">
        <div class="field">
          <label for="searchSno">学号</label>
          <input type="text" id="searchSno" name="sno" maxlength="50" placeholder="输入学号">
        </div>
        <div class="field">
          <label for="searchSname">姓名</label>
          <input type="text" id="searchSname" name="sname" maxlength="50" placeholder="输入姓名">
        </div>
        <div class="field">
          <label for="searchSclass">班级</label>
          <input type="text" id="searchSclass" name="sclass" maxlength="50" placeholder="输入班级">
        </div>
      </div>
      <div class="form-actions">
        <button type="submit" class="btn btn-primary"><i class="icon-search icon-white" aria-hidden="true"></i>查找</button>
      </div>
    </form>
  </section>
</div>

<section class="card">
  <div class="card__head">
    <div>
      <h2 class="card__title">查找结果</h2>
      <p class="card__desc">显示符合条件的学生；未执行查找时为空。</p>
    </div>
    <s:if test="slist != null && slist.size() > 0">
      <span class="count-badge"><s:property value="slist.size()" /> 人</span>
    </s:if>
  </div>

  <s:if test="slist != null && slist.size() > 0">
    <div class="table-responsive">
      <table class="table">
        <thead>
          <tr>
            <th>学号</th>
            <th>姓名</th>
            <th>班级</th>
          </tr>
        </thead>
        <tbody>
          <s:iterator value="slist">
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
      <i class="icon-search" aria-hidden="true"></i>
      <span class="empty-state__title">暂无查找结果</span>
      请在上方填写条件后点击“查找”。
    </div>
  </s:else>
</section>

<%@ include file="footer.jsp" %>
