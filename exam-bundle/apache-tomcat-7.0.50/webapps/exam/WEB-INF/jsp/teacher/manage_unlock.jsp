<%@ page language="java" contentType="text/html; charset=UTF-8"
    pageEncoding="UTF-8"%>
<%@ include file="header.jsp" %>

<div class="page-head">
  <div class="page-head__main">
    <h1 class="page-title">解除锁定</h1>
    <p class="page-subtitle">学生更换计算机或本机已登录其他学生时，可在这里解除原 IP 绑定。</p>
  </div>
  <div class="page-actions">
    <a class="btn" href="teacher_manage_summary"><i class="icon-align-justify" aria-hidden="true"></i>返回概况</a>
  </div>
</div>

<div class="grid grid--2">
  <section class="card">
    <div class="card__head">
      <div>
        <h2 class="card__title">按学生查找</h2>
        <p class="card__desc">可只填写学号、姓名或班级中的一项。</p>
      </div>
    </div>

    <form action="teacher_manage_binding_search" method="post">
      <div class="grid grid--form-3">
        <div class="field">
          <label for="bindSno">学号</label>
          <input type="text" id="bindSno" name="sno" maxlength="50" placeholder="输入学号">
        </div>
        <div class="field">
          <label for="bindSname">姓名</label>
          <input type="text" id="bindSname" name="sname" maxlength="50" placeholder="输入姓名">
        </div>
        <div class="field">
          <label for="bindSclass">班级</label>
          <input type="text" id="bindSclass" name="sclass" maxlength="50" placeholder="输入班级">
        </div>
      </div>
      <div class="form-actions">
        <button type="submit" class="btn btn-primary"><i class="icon-search icon-white" aria-hidden="true"></i>查找</button>
      </div>
    </form>
  </section>

  <section class="card">
    <div class="card__head">
      <div>
        <h2 class="card__title">按 IP 地址查找</h2>
        <p class="card__desc">用于定位某台计算机上当前登录的学生。</p>
      </div>
    </div>

    <form action="teacher_manage_binding_searchip" method="post">
      <div class="field">
        <label for="bindIp">IP 地址</label>
        <input type="text" id="bindIp" name="ip" maxlength="64" placeholder="例如：192.168.1.101">
        <span class="field__hint">支持输入完整 IP 地址进行精确查找。</span>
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
      <h2 class="card__title">登录绑定记录</h2>
      <p class="card__desc">解除绑定后，该学生可以在其他计算机重新登录。</p>
    </div>
    <s:if test="bindlist != null && bindlist.size() > 0">
      <span class="count-badge"><s:property value="bindlist.size()" /> 条</span>
    </s:if>
  </div>

  <s:if test="bindlist != null && bindlist.size() > 0">
    <div class="table-responsive">
      <table class="table">
        <thead>
          <tr>
            <th>学号</th>
            <th>姓名</th>
            <th>班级</th>
            <th>IP 地址</th>
            <th class="text-right">操作</th>
          </tr>
        </thead>
        <tbody>
          <s:iterator value="bindlist">
            <tr>
              <td class="cell-title"><s:property value="student.sno" /></td>
              <td><s:property value="student.sname" /></td>
              <td><s:property value="student.sclass" /></td>
              <td class="nowrap"><s:property value="ip" /></td>
              <td class="text-right cell-actions">
                <a class="btn btn-sm" href="teacher_manage_binding_delete?bid=<s:property value="id" />"
                   data-confirm="确定解除该学生的 IP 绑定吗？解除后该学生可以在其他计算机重新登录。">
                  <i class="icon-remove" aria-hidden="true"></i>解除锁定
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
      <i class="icon-lock" aria-hidden="true"></i>
      <span class="empty-state__title">暂无匹配的登录绑定记录</span>
      请使用上方条件查找已登录学生。
    </div>
  </s:else>
</section>

<%@ include file="footer.jsp" %>
