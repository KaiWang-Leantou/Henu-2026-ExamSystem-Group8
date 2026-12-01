<%@ page language="java" contentType="text/html; charset=UTF-8"
    pageEncoding="UTF-8"%>
<nav class="pager" aria-label="学生名单分页">
  <s:if test="pageNo == 1">
    <span class="btn btn-sm disabled" aria-disabled="true" title="第一页"><i class="icon-fast-backward" aria-hidden="true"></i></span>
  </s:if>
  <s:else>
    <a class="btn btn-sm" href="teacher_student?eid=<s:property value="eid"/>&amp;pageNo=1" title="第一页" aria-label="第一页"><i class="icon-fast-backward" aria-hidden="true"></i></a>
  </s:else>

  <s:if test="pageNo == 1">
    <span class="btn btn-sm disabled" aria-disabled="true" title="前一页"><i class="icon-step-backward" aria-hidden="true"></i></span>
  </s:if>
  <s:else>
    <a class="btn btn-sm" href="teacher_student?eid=<s:property value="eid"/>&amp;pageNo=<s:property value="pageNo-1"/>" title="前一页" aria-label="前一页"><i class="icon-step-backward" aria-hidden="true"></i></a>
  </s:else>

  <form class="pager__jump" action="teacher_student" method="get">
    <input type="hidden" name="eid" value="<s:property value="eid"/>">
    <input class="input input--tiny" type="text" name="pageNo"
           placeholder="<s:property value="pageNo"/>/<s:property value="pageCount"/>"
           aria-label="页码，共 <s:property value="pageCount"/> 页">
    <button class="btn btn-sm" type="submit" title="前往指定页" aria-label="前往指定页"><i class="icon-play" aria-hidden="true"></i></button>
  </form>

  <s:if test="pageNo == pageCount">
    <span class="btn btn-sm disabled" aria-disabled="true" title="后一页"><i class="icon-step-forward" aria-hidden="true"></i></span>
  </s:if>
  <s:else>
    <a class="btn btn-sm" href="teacher_student?eid=<s:property value="eid"/>&amp;pageNo=<s:property value="pageNo+1"/>" title="后一页" aria-label="后一页"><i class="icon-step-forward" aria-hidden="true"></i></a>
  </s:else>

  <s:if test="pageNo == pageCount">
    <span class="btn btn-sm disabled" aria-disabled="true" title="最后一页"><i class="icon-fast-forward" aria-hidden="true"></i></span>
  </s:if>
  <s:else>
    <a class="btn btn-sm" href="teacher_student?eid=<s:property value="eid"/>&amp;pageNo=<s:property value="pageCount"/>" title="最后一页" aria-label="最后一页"><i class="icon-fast-forward" aria-hidden="true"></i></a>
  </s:else>
</nav>
