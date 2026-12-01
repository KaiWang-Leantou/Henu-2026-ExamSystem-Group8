/* ============================================================
 * 上机考试系统 · 教师端轻量交互（保持原 Bootstrap 2.1 视觉）
 * 仅补充确认提示、文件名显示和考试时间必填校验，不改变页面样式。
 * ============================================================ */
(function ($) {
  'use strict';

  $(function () {
    $('a[data-confirm]').on('click', function () {
      var message = $(this).attr('data-confirm');
      return message ? window.confirm(message) : true;
    });

    $('input[type="file"]').on('change', function () {
      var name = this.value ? this.value.replace(/^.*[\\\/]/, '') : '未选择文件';
      var $hint = $(this).next('.file-name');
      if (!$hint.length) {
        $hint = $('<span class="muted file-name"></span>');
        $(this).after($hint);
      }
      $hint.text(' ' + name);
    });

    $('form').on('submit', function () {
      var $etime = $('#etime');
      if ($etime.length && !$.trim($etime.val())) {
        window.alert('请选择考试时间。');
        return false;
      }
    });
  });
})(jQuery);
