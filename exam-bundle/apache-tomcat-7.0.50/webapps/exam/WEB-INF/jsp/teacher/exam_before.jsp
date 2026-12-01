<%@ page language="java" contentType="text/html; charset=UTF-8"
    pageEncoding="UTF-8"%>
<%@ include file="header.jsp" %>

<div class="page-head">
  <div class="page-head__main">
    <h1 class="page-title">考前管理</h1>
    <p class="page-subtitle">新建考试、上传试卷、维护学生名单；开启考试后信息将不可再编辑。</p>
  </div>
  <div class="page-actions">
    <a class="btn" href="teacher_main"><i class="icon-home" aria-hidden="true"></i>返回工作台</a>
  </div>
</div>

<section class="card">
  <div class="card__head">
    <div>
      <h2 class="card__title">新建考试</h2>
      <p class="card__desc">填写考试名称与计划时间；勾选“自动开始”后，系统会在到达时间后自动开启。</p>
    </div>
  </div>

  <form action="teacher_exam_insert" enctype="multipart/form-data" method="post" data-date-form>
    <div class="grid grid--form-3">
      <div class="field">
        <label for="ename">考试名称 <span class="req">*</span></label>
        <input type="text" id="ename" name="ename" required maxlength="100" placeholder="例如：2026 级程序设计上机考试">
      </div>

      <div class="field">
        <label for="etime-display">考试时间 <span class="req">*</span></label>
        <div class="input-append date" id="datetimepicker" data-link-field="etime">
          <input class="input" id="etime-display" type="text" placeholder="选择考试时间" readonly>
          <span class="add-on"><i class="icon-th" aria-hidden="true"></i></span>
        </div>
        <input type="hidden" id="etime" name="etime">
        <span class="field__error">请选择考试时间。</span>
      </div>

      <div class="field">
        <span class="field-label">开始方式</span>
        <label class="check" for="eautostart">
          <input type="checkbox" id="eautostart" name="eautostart" value="true">
          到达考试时间后自动开始
        </label>
        <span class="field__hint">未勾选时，需要主考教师在“编辑考试”中手动开启。</span>
      </div>
    </div>
    <div class="form-actions">
      <button type="submit" class="btn btn-primary"><i class="icon-plus icon-white" aria-hidden="true"></i>创建考试</button>
      <span class="form-note">创建后可在下方列表进入编辑，继续上传试卷和导入学生。</span>
    </div>
  </form>
</section>

<section class="card">
  <div class="card__head">
    <div>
      <h2 class="card__title">考试列表</h2>
      <p class="card__desc">只列出未结束的考试可编辑入口；已结束考试请到“考后处理”中操作。</p>
    </div>
    <span class="count-badge"><s:property value="elist == null ? 0 : elist.size()" /> 场</span>
  </div>

  <div class="table-responsive">
    <table class="table">
      <thead>
        <tr>
          <th>考试名称</th>
          <th>考试时间</th>
          <th>创建人</th>
          <th>状态</th>
          <th>试卷</th>
          <th>自动开始</th>
          <th class="text-right">操作</th>
        </tr>
      </thead>
      <tbody>
        <s:if test="elist == null || elist.size() == 0">
          <tr>
            <td colspan="7" class="empty">
              <i class="icon-file" aria-hidden="true"></i>
              还没有创建考试，请使用上方表单创建第一场考试。
            </td>
          </tr>
        </s:if>
        <s:else>
          <s:iterator value="elist">
            <tr>
              <td>
                <div class="cell-title"><s:property value="ename" /></div>
                <div class="cell-sub">考试编号 #<s:property value="id" /></div>
              </td>
              <td class="nowrap">
                <s:if test="etime != null"><s:date name="etime" format="yyyy-MM-dd HH:mm" /></s:if>
                <s:else>—</s:else>
              </td>
              <td>
                <s:if test="teacher != null"><s:property value="teacher.tname" /></s:if>
                <s:else>—</s:else>
              </td>
              <td>
                <div class="status-stack">
                  <s:if test="eactive"><span class="status status--success"><span class="status__dot"></span>进行中</span></s:if>
                  <s:if test="efinish"><span class="status status--muted">已结束</span></s:if>
                  <s:if test="earchived"><span class="status status--info">已归档</span></s:if>
                  <s:if test="ecleared"><span class="status status--muted">已清理</span></s:if>
                  <s:if test="!eactive && !efinish && !earchived && !ecleared">
                    <span class="status status--warning">未开始</span>
                  </s:if>
                </div>
              </td>
              <td>
                <s:if test='epaper!=null && !epaper.equals("")'>
                  <span class="status status--success">已上传</span>
                </s:if>
                <s:else>
                  <span class="status status--muted">未上传</span>
                </s:else>
              </td>
              <td>
                <s:if test="eautostart">
                  <span class="status status--info">自动</span>
                </s:if>
                <s:else>
                  <span class="status status--muted">手动</span>
                </s:else>
              </td>
              <td class="text-right cell-actions">
                <s:if test="(eactive==null || !eactive) && (efinish==null || !efinish)">
                  <a class="btn btn-sm" href="teacher_exam_modify?id=<s:property value="id" />">
                    <i class="icon-edit" aria-hidden="true"></i>编辑
                  </a>
                </s:if>
                <s:else>
                  <span class="text-muted">—</span>
                </s:else>
              </td>
            </tr>
          </s:iterator>
        </s:else>
      </tbody>
    </table>
  </div>
</section>

<%@ include file="footer.jsp" %>
