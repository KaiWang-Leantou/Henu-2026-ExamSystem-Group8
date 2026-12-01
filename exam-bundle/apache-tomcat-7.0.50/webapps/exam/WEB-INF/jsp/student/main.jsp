<%@ page language="java" contentType="text/html; charset=UTF-8"
    pageEncoding="UTF-8"%>
<%@ include file="header.jsp" %>

<div class="container-fluid">
	<div class="row-fluid">
		<div class="span6">
			<div class="exam-form">
				<h3>试卷下载</h3>
				<p class="muted">请先下载本次考试试卷，按考试要求完成答题。</p>
				<s:if test='exam.epaper!=null && !exam.epaper.equals("")'>
					<p>
						<a class="btn" target="_blank" href="student_exam_download?id=<s:property value="exam.id"/>">
							<i class="icon-download"></i> 下载试卷
						</a>
					</p>
				</s:if>
				<s:else>
					<div class="exam-info">本次考试没有电子试卷。</div>
				</s:else>
				<p class="muted help-block">下载后请确认文件完整，并妥善保存答题文件。</p>
			</div>
		</div>

		<div class="span6">
			<div class="exam-form">
				<h3>答案上传</h3>
				<p>请将完成的部分或全部答案打包后上传；同名文件多次上传会覆盖之前的文件。</p>
				<form action="student_exam_upload" enctype="multipart/form-data" method="post">
					<p>
						<input type="file" name="answer" required />
					</p>
					<p>
						<input type="submit" class="btn btn-primary" value="上传答案" />
					</p>
				</form>
				<p class="muted help-block">考试结束前可以多次上传，系统以最后一次上传的文件为准。</p>
				<p>
					<a class="btn btn-small" href="student_exam_listdir">
						<i class="icon-eye-open"></i> 查看已提交文件
					</a>
				</p>
			</div>
		</div>
	</div>
</div>

<%@ include file="footer.jsp" %>
