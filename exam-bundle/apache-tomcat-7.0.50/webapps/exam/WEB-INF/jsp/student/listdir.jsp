<%@ page language="java" contentType="text/html; charset=UTF-8"
    pageEncoding="UTF-8"%>
<%@ include file="header.jsp" %>

<div class="container-fluid">
	<div class="row-fluid">
		<div class="span12">
			<h4>已上传文件列表</h4>
			<p class="muted">显示本人在本次考试中已经上传的文件；同一文件名的再次上传会覆盖旧文件。</p>
			<s:actionerror cssClass="exam-alert" />

			<table class="table table-striped table-bordered">
				<thead>
					<tr>
						<th class="span4">文件名</th>
						<th class="span4">文件大小</th>
						<th class="span4">上传时间</th>
					</tr>
				</thead>
				<tbody>
					<s:if test="dirlist == null || dirlist.size() == 0">
						<tr>
							<td colspan="3" class="center muted">暂无提交记录。</td>
						</tr>
					</s:if>
					<s:else>
						<s:iterator value="dirlist" var="o">
							<tr>
								<td><s:property value="#o[0]"/></td>
								<td><s:property value="#o[1]"/></td>
								<td><s:property value="#o[2]"/></td>
							</tr>
						</s:iterator>
					</s:else>
				</tbody>
			</table>

			<p>
				<a class="btn btn-small" href="student_main">
					<i class="icon-home"></i> 返回首页
				</a>
			</p>
		</div>
	</div>

	<div class="row-fluid">
		<div class="span12">
			<div class="exam-form">
				<h4>答案上传</h4>
				<p>请将答案文件打包后上传；同名文件多次上传会覆盖之前的文件。</p>
				<form action="student_exam_upload" enctype="multipart/form-data" method="post">
					<p>
						<input type="file" name="answer" required />
					</p>
					<p>
						<input type="submit" class="btn btn-primary" value="上传答案" />
					</p>
				</form>
				<p class="muted help-block">考试结束前可以多次上传，系统以最后一次上传的文件为准。</p>
			</div>
		</div>
	</div>
</div>

<%@ include file="footer.jsp" %>
