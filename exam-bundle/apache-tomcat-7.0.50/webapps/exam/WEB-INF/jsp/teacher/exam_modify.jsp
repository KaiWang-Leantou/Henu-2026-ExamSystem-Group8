<%@ page language="java" contentType="text/html; charset=UTF-8"
    pageEncoding="UTF-8"%>
<%@ include file="header.jsp" %>

<div class="page-head">
  <div class="page-head__main">
    <a class="back-link" href="teacher_exam_before"><i class="icon-arrow-left" aria-hidden="true"></i>返回考试列表</a>
    <h1 class="page-title">编辑考试</h1>
    <p class="page-subtitle"><s:property value="exam.ename" /> · 考试编号 #<s:property value="exam.id" /></p>
  </div>
  <div class="page-actions">
    <span class="status <s:if test='exam.epaper!=null && !exam.epaper.equals("")'>status--success</s:if><s:else>status--muted</s:else>">
      <s:if test='exam.epaper!=null && !exam.epaper.equals("")'>试卷已上传</s:if>
      <s:else>试卷未上传</s:else>
    </span>
  </div>
</div>

<div class="grid grid--2">
  <section class="card">
    <div class="card__head">
      <div>
        <h2 class="card__title">基本信息</h2>
        <p class="card__desc">开启考试后，考试名称、时间与自动开始设置将不可再修改。</p>
      </div>
    </div>

    <form action="teacher_exam_update" method="post" data-date-form>
      <input type="hidden" name="id" value="<s:property value="exam.id"/>">

      <div class="field">
        <label for="ename">考试名称 <span class="req">*</span></label>
        <input type="text" id="ename" name="ename" required maxlength="100"
               value="<s:property value="exam.ename"/>">
      </div>

      <div class="field">
        <label for="etime-display">考试时间 <span class="req">*</span></label>
        <div class="input-append date" id="datetimepicker" data-link-field="etime">
          <input class="input" id="etime-display" type="text"
                 value="<s:date name="exam.etime" format="yyyy-MM-dd HH:mm"/>" readonly>
          <span class="add-on"><i class="icon-th" aria-hidden="true"></i></span>
        </div>
        <input type="hidden" id="etime" name="etime"
               value="<s:date name="exam.etime" format="yyyy-MM-dd'T'HH:mm:ss"/>">
        <span class="field__error">请选择考试时间。</span>
      </div>

      <div class="field">
        <label class="check" for="eautostart">
          <input type="checkbox" id="eautostart" name="eautostart" value="true"
                 <s:if test="exam.eautostart">checked</s:if>>
          到达考试时间后自动开始
        </label>
      </div>

      <div class="form-actions">
        <button type="submit" class="btn btn-primary"><i class="icon-ok icon-white" aria-hidden="true"></i>保存修改</button>
      </div>
    </form>
  </section>

  <section class="card">
    <div class="card__head">
      <div>
        <h2 class="card__title">试卷文件</h2>
        <p class="card__desc">学生将在考试首页下载该文件；再次上传会替换原试卷。</p>
      </div>
    </div>

    <s:if test='exam.epaper!=null && !exam.epaper.equals("")'>
      <div class="info-line">
        <span><i class="icon-file" aria-hidden="true"></i> 试卷文件已上传，可下载查看</span>
        <a class="btn btn-sm" href="teacher_exam_download?id=<s:property value="exam.id"/>">
          <i class="icon-download" aria-hidden="true"></i>下载查看
        </a>
      </div>
    </s:if>
    <s:else>
      <div class="alert alert--warning">
        <span class="alert__title">尚未上传试卷</span>
        上传后学生才能下载；开启考试前建议先确认试卷内容。
      </div>
    </s:else>

    <form action="teacher_exam_upload" enctype="multipart/form-data" method="post" data-once
          <s:if test='exam.epaper!=null && !exam.epaper.equals("")'>data-confirm="再次上传将替换现有试卷，原文件将不可访问。确定继续吗？"</s:if>>
      <input type="hidden" name="id" value="<s:property value="exam.id"/>">
      <div class="field">
        <label for="paperFile">选择试卷文件</label>
        <div class="file-field">
          <input class="file-field__input" type="file" id="paperFile" name="paper" required>
          <label class="file-field__label" for="paperFile">
            <i class="icon-folder-open" aria-hidden="true"></i>选择文件
          </label>
          <span class="file-field__name">未选择文件</span>
        </div>
      </div>
      <div class="form-actions">
        <s:if test='exam.epaper!=null && !exam.epaper.equals("")'>
          <button type="submit" class="btn btn-warning"><i class="icon-refresh icon-white" aria-hidden="true"></i>替换试卷</button>
        </s:if>
        <s:else>
          <button type="submit" class="btn btn-primary"><i class="icon-upload icon-white" aria-hidden="true"></i>上传试卷</button>
        </s:else>
      </div>
    </form>
  </section>

  <section class="card">
    <div class="card__head">
      <div>
        <h2 class="card__title">学生名单</h2>
        <p class="card__desc">只有名单中的学生，才能在考试开启后登录。</p>
      </div>
    </div>

    <div class="info-line">
      <span><i class="icon-user" aria-hidden="true"></i> 当前名单人数：<strong><s:property value="@xq.exam.service.StudentManager@getUsersCount(exam.id)"/></strong></span>
      <span class="text-muted">可单个添加，也可批量导入</span>
    </div>

    <form action="teacher_student" method="post">
      <input type="hidden" name="eid" value="<s:property value="exam.id"/>">
      <div class="form-actions mt-2">
        <button type="submit" class="btn btn-primary"><i class="icon-list icon-white" aria-hidden="true"></i>管理学生名单</button>
      </div>
    </form>
  </section>

  <section class="card card--accent">
    <div class="card__head">
      <div>
        <h2 class="card__title">开启考试</h2>
        <p class="card__desc">开启后学生即可登录，考试信息不可再编辑。</p>
      </div>
    </div>

    <form action="teacher_exam_active" method="post"
          data-confirm="确定开启这场考试吗？开启后考试信息不可再编辑，学生将可以登录。">
      <input type="hidden" name="id" value="<s:property value="exam.id"/>">

      <div class="start-panel">
        <s:if test="#application.examid!=null && #application.examid>0">
          <div class="alert alert--danger mb-0">
            <span class="alert__title">已有考试正在进行</span>
            当前考试（<s:property value="#application.exam"/>）尚未结束，系统不允许同时进行多场考试。
          </div>
          <button type="button" class="btn btn-danger btn-lg disabled" aria-disabled="true">
            <i class="icon-off icon-white" aria-hidden="true"></i>无法开启
          </button>
        </s:if>
        <s:else>
          <s:if test="@java.lang.Math@abs(exam.etime.getTime()-(new java.util.Date()).getTime())>#application.config.timegap*60*1000">
            <div class="alert alert--warning mb-0">
              <span class="alert__title">当前时间与考试时间相差过多</span>
              请在考试计划时间前后 <s:property value="#application.config.timegap"/> 分钟内手动开启。
            </div>
            <button type="button" class="btn btn-warning btn-lg disabled" aria-disabled="true">
              <i class="icon-off icon-white" aria-hidden="true"></i>暂时不能开启
            </button>
          </s:if>
          <s:else>
            <s:if test='exam.epaper==null || exam.epaper.equals("")'>
              <div class="alert alert--warning mb-0">
                <span class="alert__title">尚未上传试卷</span>
                建议先上传试卷，再开启考试。
              </div>
              <button type="submit" class="btn btn-warning btn-lg">
                <i class="icon-off icon-white" aria-hidden="true"></i>仍然开启
              </button>
            </s:if>
            <s:else>
              <div class="alert alert--success mb-0">
                <span class="alert__title">准备就绪</span>
                试卷已上传，当前时间符合开启条件，可以开启考试。
              </div>
              <button type="submit" class="btn btn-success btn-lg">
                <i class="icon-off icon-white" aria-hidden="true"></i>开启考试
              </button>
            </s:else>
          </s:else>
        </s:else>
      </div>
    </form>
  </section>
</div>

<%@ include file="footer.jsp" %>
