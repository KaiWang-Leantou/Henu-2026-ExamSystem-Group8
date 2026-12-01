<%@ page language="java" contentType="text/html; charset=UTF-8"
    pageEncoding="UTF-8"%>
<%@ taglib prefix="s" uri="/struts-tags"%>
<s:if test="#application.notify != null && #application.notify.size() > 0">
	<div class="alert alert-info">
		<h4>考试通知</h4>
		<s:iterator value="#application.notify">
			<p><s:property /></p>
		</s:iterator>
	</div>
</s:if>
