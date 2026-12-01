<%@ page language="java" contentType="text/html; charset=UTF-8"
    pageEncoding="UTF-8"%>
<%@ include file="header.jsp" %>

<div class="page-head">
  <div class="page-head__main">
    <h1 class="page-title">考后处理</h1>
    <p class="page-subtitle">结束考试、下载答卷、导出提交记录；清理前请先完成答卷打包下载。</p>
  </div>
  <div class="page-actions">
    <a class="btn" href="teacher_main"><i class="icon-home" aria-hidden="true"></i>返回工作台</a>
  </div>
</div>

<div class="alert alert--info">
  <span class="alert__title">操作顺序</span>
  结束考试 → 打包下载学生答卷 → 导出提交记录 → 清理考试 → 删除考试。清理后的数据不可恢复。
</div>

<section class="card">
  <div class="card__head">
    <div>
      <h2 class="card__title">考试列表</h2>
      <p class="card__desc">仅主考教师可结束本人创建的考试；下载与导出对已结束考试开放。</p>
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
              <i class="icon-check" aria-hidden="true"></i>
              暂无考试记录。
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
                <div class="action-stack">
                  <s:if test="eactive">
                    <a class="btn btn-sm btn-warning" href="teacher_exam_finish?id=<s:property value="id" />"
                       data-confirm="确定结束本场考试吗？结束后学生将不能再提交答案。">
                      <i class="icon-off icon-white" aria-hidden="true"></i>停止考试
                    </a>
                  </s:if>
                  <s:if test="!ecleared && efinish">
                    <a class="btn btn-sm" href="teacher_exam_zip?eid=<s:property value="id" />" title="打包下载学生提交文件">
                      <i class="icon-download-alt" aria-hidden="true"></i>下载答卷
                    </a>
                    <a class="btn btn-sm" href="teacher_exam_export?eid=<s:property value="id" />" title="导出学生提交记录">
                      <i class="icon-book" aria-hidden="true"></i>导出记录
                    </a>
                  </s:if>
                  <s:if test="#application.config.candelete">
                    <s:if test="!ecleared && earchived">
                      <a class="btn btn-sm" href="teacher_exam_clear?id=<s:property value="id" />"
                         data-confirm="清理将删除本场考试的学生、登录绑定、提交记录和提交文件，且不可恢复。请确认已打包下载答卷。">
                        <i class="icon-remove-sign" aria-hidden="true"></i>清理
                      </a>
                    </s:if>
                    <s:if test="ecleared">
                      <a class="btn btn-sm btn-danger" href="teacher_exam_delete?id=<s:property value="id" />"
                         data-confirm="确定删除这场已清理的考试吗？删除后考试记录将不可恢复。">
                        <i class="icon-trash icon-white" aria-hidden="true"></i>删除
                      </a>
                    </s:if>
                  </s:if>
                </div>
              </td>
            </tr>
          </s:iterator>
        </s:else>
      </tbody>
    </table>
  </div>
</section>

<%@ include file="footer.jsp" %>
