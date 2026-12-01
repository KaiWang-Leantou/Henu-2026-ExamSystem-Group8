<%@ page language="java" contentType="text/html; charset=UTF-8"
    pageEncoding="UTF-8"%>
<%@ include file="header.jsp" %>

		<div class="row vertical-center">
			<div class="exam-login">
				<h4>发生错误！</h4>
				<div class="exam-form">
					<p>请检查上传文件或当前考试状态，然后重试。</p>
					<p>错误信息：</p>
					<s:actionerror cssClass="exam-alert" />
					<p class="muted">如果问题仍然存在，请联系监考教师。</p>
					<p>
						<a class="btn btn-primary" href="student_main">
							<i class="icon-home icon-white"></i> 返回考试首页
						</a>
					</p>
				</div>
			</div>
		</div>

<%@ include file="footer.jsp" %>
