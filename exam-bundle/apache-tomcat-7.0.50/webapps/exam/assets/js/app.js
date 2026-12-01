/* ============================================================
 * 上机考试系统 · 通用交互脚本
 * 原生 JavaScript，不新增第三方依赖；JSP 页面统一在页脚加载。
 * 约定：UTF-8 / LF
 * ============================================================ */
(function () {
  'use strict';

  var doc = document;
  var body = doc.body;

  function qs(selector, root) {
    return (root || doc).querySelector(selector);
  }

  function qsa(selector, root) {
    return Array.prototype.slice.call((root || doc).querySelectorAll(selector));
  }

  function on(el, event, handler) {
    if (el) {
      el.addEventListener(event, handler);
    }
  }

  function lastSegment(value) {
    var clean = String(value || '').split('?')[0].split('#')[0].replace(/\/+$/, '');
    var parts = clean.split('/');
    return (parts[parts.length - 1] || '').replace(/\.action$/i, '');
  }

  /* ------------------------------------------------------------
   * 1. 导航高亮
   * JSP 页面没有统一的 action 名称变量，按 URL 末段匹配；
   * 子页面通过别名映射到所属导航项。
   * ---------------------------------------------------------- */
  var actionAliases = {
    teacher_exam_before: 'teacher_exam_before',
    teacher_exam_modify: 'teacher_exam_before',
    teacher_exam_update: 'teacher_exam_before',
    teacher_exam_upload: 'teacher_exam_before',
    teacher_exam_active: 'teacher_exam_before',
    teacher_exam_download: 'teacher_exam_before',
    teacher_student: 'teacher_exam_before',
    teacher_student_insert: 'teacher_exam_before',
    teacher_student_delete: 'teacher_exam_before',
    teacher_student_upload: 'teacher_exam_before',

    teacher_exam_after: 'teacher_exam_after',
    teacher_exam_finish: 'teacher_exam_after',
    teacher_exam_reactive: 'teacher_exam_after',
    teacher_exam_zip: 'teacher_exam_after',
    teacher_exam_export: 'teacher_exam_after',
    teacher_exam_clear: 'teacher_exam_after',
    teacher_exam_delete: 'teacher_exam_after',

    teacher_manage_summary: 'teacher_manage_summary',
    teacher_manage_showbind: 'teacher_manage_summary',
    teacher_manage_showunbind: 'teacher_manage_summary',
    teacher_manage_showsubmit: 'teacher_manage_summary',
    teacher_manage_showunsubmit: 'teacher_manage_summary',

    teacher_manage_student: 'teacher_manage_student',
    teacher_manage_student_insert: 'teacher_manage_student',
    teacher_manage_student_search: 'teacher_manage_student',

    teacher_manage_unlock: 'teacher_manage_unlock',
    teacher_manage_binding_search: 'teacher_manage_unlock',
    teacher_manage_binding_searchip: 'teacher_manage_unlock',
    teacher_manage_binding_delete: 'teacher_manage_unlock',

    teacher_manage_notify: 'teacher_manage_notify',
    teacher_manage_notify_add: 'teacher_manage_notify',
    teacher_manage_notify_del: 'teacher_manage_notify',

    admin_teacher: 'admin_teacher',
    admin_teacher_modify: 'admin_teacher',
    admin_teacher_insert: 'admin_teacher',
    admin_teacher_update: 'admin_teacher',
    admin_teacher_delete: 'admin_teacher',

    admin_exam: 'admin_exam',
    admin_exam_clear: 'admin_exam',
    admin_exam_delete: 'admin_exam',

    admin_config: 'admin_config',
    admin_config_update: 'admin_config',

    student_main: 'student_main',
    student_exam_download: 'student_main',
    student_exam_upload: 'student_exam_listdir',
    student_exam_listdir: 'student_exam_listdir'
  };

  function markActiveNavigation() {
    var current = lastSegment(window.location.pathname);
    var pageKey = actionAliases[current] || current;
    if (!pageKey) {
      return;
    }

    qsa('.app-nav a[href]').forEach(function (link) {
      var key = lastSegment(link.getAttribute('href'));
      if (key !== pageKey) {
        return;
      }

      link.classList.add('is-active');
      link.setAttribute('aria-current', 'page');

      var item = link.closest('li');
      if (item) {
        item.classList.add('is-active');
      }

      var group = link.closest('.has-menu');
      if (group) {
        group.classList.add('is-active');
        var toggle = group.querySelector('.has-menu__toggle');
        if (toggle) {
          toggle.classList.add('is-active');
        }
      }
    });
  }

  /* ------------------------------------------------------------
   * 2. 移动端导航
   * ---------------------------------------------------------- */
  var appHeader = qs('.app-header');
  var navToggle = qs('.nav-toggle');

  function closeMobileNav() {
    if (!appHeader) {
      return;
    }
    appHeader.classList.remove('is-open');
    if (navToggle) {
      navToggle.setAttribute('aria-expanded', 'false');
    }
  }

  on(navToggle, 'click', function (event) {
    event.preventDefault();
    if (!appHeader) {
      return;
    }
    var open = appHeader.classList.toggle('is-open');
    navToggle.setAttribute('aria-expanded', open ? 'true' : 'false');
  });

  qsa('.app-nav a').forEach(function (link) {
    on(link, 'click', function () {
      if (window.innerWidth <= 900) {
        closeMobileNav();
      }
    });
  });

  /* ------------------------------------------------------------
   * 3. 下拉菜单与用户菜单
   * ---------------------------------------------------------- */
  function closeMenus(except) {
    qsa('.has-menu.is-open').forEach(function (item) {
      if (item !== except) {
        item.classList.remove('is-open');
        var toggle = item.querySelector('.has-menu__toggle');
        if (toggle) {
          toggle.setAttribute('aria-expanded', 'false');
        }
      }
    });

    qsa('.user-menu.is-open').forEach(function (item) {
      if (item !== except) {
        item.classList.remove('is-open');
        var toggle = item.querySelector('.user-menu__button');
        if (toggle) {
          toggle.setAttribute('aria-expanded', 'false');
        }
      }
    });
  }

  qsa('.has-menu').forEach(function (item) {
    var toggle = item.querySelector('.has-menu__toggle');
    on(toggle, 'click', function (event) {
      event.preventDefault();
      event.stopPropagation();
      var open = item.classList.toggle('is-open');
      toggle.setAttribute('aria-expanded', open ? 'true' : 'false');
      if (open) {
        closeMenus(item);
      }
    });
  });

  qsa('.user-menu').forEach(function (menu) {
    var toggle = menu.querySelector('.user-menu__button');
    on(toggle, 'click', function (event) {
      event.preventDefault();
      event.stopPropagation();
      var open = menu.classList.toggle('is-open');
      toggle.setAttribute('aria-expanded', open ? 'true' : 'false');
      if (open) {
        closeMenus(menu);
      }
    });

    qsa('.user-menu__item', menu).forEach(function (item) {
      on(item, 'click', function () {
        closeMenus();
      });
    });
  });

  on(doc, 'click', function (event) {
    if (appHeader && !appHeader.contains(event.target)) {
      closeMobileNav();
    }
    if (!event.target.closest('.has-menu') && !event.target.closest('.user-menu')) {
      closeMenus();
    }
  });

  on(doc, 'keydown', function (event) {
    if (event.key === 'Escape' || event.key === 'Esc') {
      closeMenus();
      closeMobileNav();
    }
  });

  /* ------------------------------------------------------------
   * 4. 登录身份标签页
   * ---------------------------------------------------------- */
  var authTabs = qsa('.auth-tab');
  var authPanes = qsa('.auth-pane');

  function activateAuthTab(tab) {
    if (!tab) {
      return;
    }

    authTabs.forEach(function (item) {
      var active = item === tab;
      item.classList.toggle('is-active', active);
      item.setAttribute('aria-selected', active ? 'true' : 'false');
      item.setAttribute('tabindex', active ? '0' : '-1');
    });

    var paneId = tab.getAttribute('aria-controls');
    authPanes.forEach(function (pane) {
      var active = pane.id === paneId;
      pane.classList.toggle('is-active', active);
      pane.hidden = !active;
    });
  }

  if (authTabs.length) {
    var initialTab = qs('.auth-tab.is-active') || authTabs[0];
    activateAuthTab(initialTab);

    authTabs.forEach(function (tab, index) {
      on(tab, 'click', function () {
        activateAuthTab(tab);
      });

      on(tab, 'keydown', function (event) {
        var nextIndex = -1;
        if (event.key === 'ArrowRight' || event.key === 'ArrowDown') {
          nextIndex = (index + 1) % authTabs.length;
        } else if (event.key === 'ArrowLeft' || event.key === 'ArrowUp') {
          nextIndex = (index - 1 + authTabs.length) % authTabs.length;
        } else if (event.key === 'Home') {
          nextIndex = 0;
        } else if (event.key === 'End') {
          nextIndex = authTabs.length - 1;
        }

        if (nextIndex >= 0) {
          event.preventDefault();
          activateAuthTab(authTabs[nextIndex]);
          authTabs[nextIndex].focus();
        }
      });
    });
  }

  /* ------------------------------------------------------------
   * 5. 二次确认层
   * ---------------------------------------------------------- */
  var confirmLayer = null;
  var confirmMessage = null;
  var confirmOk = null;
  var confirmCancel = null;
  var confirmPreviousFocus = null;
  var confirmCallback = null;

  function ensureConfirmLayer() {
    if (confirmLayer) {
      return;
    }

    confirmLayer = doc.createElement('div');
    confirmLayer.className = 'confirm-layer';
    confirmLayer.setAttribute('aria-hidden', 'true');
    confirmLayer.innerHTML =
      '<div class="confirm-box" role="alertdialog" aria-modal="true" aria-labelledby="appConfirmTitle" aria-describedby="appConfirmMessage">' +
      '<h3 id="appConfirmTitle">请确认操作</h3>' +
      '<p id="appConfirmMessage"></p>' +
      '<div class="confirm-actions">' +
      '<button type="button" class="btn" data-confirm-cancel>取消</button>' +
      '<button type="button" class="btn btn-danger" data-confirm-ok>确定</button>' +
      '</div>' +
      '</div>';

    body.appendChild(confirmLayer);
    confirmMessage = confirmLayer.querySelector('#appConfirmMessage');
    confirmOk = confirmLayer.querySelector('[data-confirm-ok]');
    confirmCancel = confirmLayer.querySelector('[data-confirm-cancel]');

    on(confirmCancel, 'click', closeConfirm);
    on(confirmOk, 'click', function () {
      var callback = confirmCallback;
      closeConfirm();
      if (typeof callback === 'function') {
        callback();
      }
    });

    on(confirmLayer, 'click', function (event) {
      if (event.target === confirmLayer) {
        closeConfirm();
      }
    });

    on(doc, 'keydown', function (event) {
      if (!confirmLayer || !confirmLayer.classList.contains('is-open')) {
        return;
      }
      if (event.key === 'Escape' || event.key === 'Esc') {
        closeConfirm();
      }
    });
  }

  function openConfirm(message, callback) {
    ensureConfirmLayer();
    confirmCallback = callback;
    confirmMessage.textContent = message || '确定执行此操作吗？';
    confirmLayer.classList.add('is-open');
    confirmLayer.setAttribute('aria-hidden', 'false');
    body.classList.add('confirm-open');
    confirmPreviousFocus = doc.activeElement;
    window.setTimeout(function () {
      if (confirmCancel) {
        confirmCancel.focus();
      }
    }, 20);
  }

  function closeConfirm() {
    if (!confirmLayer) {
      return;
    }
    confirmLayer.classList.remove('is-open');
    confirmLayer.setAttribute('aria-hidden', 'true');
    body.classList.remove('confirm-open');
    confirmCallback = null;
    if (confirmPreviousFocus && typeof confirmPreviousFocus.focus === 'function') {
      confirmPreviousFocus.focus();
    }
  }

  /* 链接型危险操作 */
  on(doc, 'click', function (event) {
    var link = event.target.closest('a[data-confirm]');
    if (!link) {
      return;
    }

    event.preventDefault();
    openConfirm(link.getAttribute('data-confirm'), function () {
      if (link.target === '_blank') {
        window.open(link.href, '_blank');
      } else {
        window.location.href = link.href;
      }
    });
  });

  /* 表单型危险操作 */
  qsa('form[data-confirm]').forEach(function (form) {
    on(form, 'submit', function (event) {
      if (form.getAttribute('data-confirmed') === '1') {
        form.removeAttribute('data-confirmed');
        return;
      }

      event.preventDefault();
      openConfirm(form.getAttribute('data-confirm'), function () {
        form.setAttribute('data-confirmed', '1');
        HTMLFormElement.prototype.submit.call(form);
      });
    });
  });

  /* ------------------------------------------------------------
   * 6. 修改口令：两次新口令一致性
   * ---------------------------------------------------------- */
  qsa('form[data-password-form]').forEach(function (form) {
    var first = form.querySelector('input[name="newpass1"]');
    var second = form.querySelector('input[name="newpass2"]');
    var error = form.querySelector('[data-password-error]');
    var field = second ? second.closest('.field') : null;

    function clearError() {
      if (field) {
        field.classList.remove('has-error');
      }
      if (error) {
        error.textContent = '两次输入的新口令不一致。';
      }
    }

    if (first) {
      on(first, 'input', clearError);
    }
    if (second) {
      on(second, 'input', clearError);
    }

    on(form, 'submit', function (event) {
      if (!first || !second) {
        return;
      }
      if (first.value !== second.value) {
        event.preventDefault();
        if (field) {
          field.classList.add('has-error');
        }
        if (error) {
          error.textContent = '两次输入的新口令不一致。';
        }
        second.focus();
      }
    });
  });

  /* ------------------------------------------------------------
   * 7. 文件选择：显示文件名与大小
   * ---------------------------------------------------------- */
  function formatBytes(bytes) {
    if (!bytes) {
      return '0 B';
    }
    var units = ['B', 'KB', 'MB', 'GB'];
    var index = Math.floor(Math.log(bytes) / Math.log(1024));
    if (index < 0) {
      index = 0;
    }
    if (index > units.length - 1) {
      index = units.length - 1;
    }
    var value = bytes / Math.pow(1024, index);
    return (index === 0 ? value : value.toFixed(1)) + ' ' + units[index];
  }

  qsa('.file-field__input').forEach(function (input) {
    var wrapper = input.closest('.file-field');
    var label = wrapper ? wrapper.querySelector('.file-field__name') : null;
    if (!label) {
      return;
    }

    on(input, 'change', function () {
      if (!input.files || !input.files.length) {
        label.textContent = '未选择文件';
        return;
      }
      var file = input.files[0];
      label.textContent = file.name + ' · ' + formatBytes(file.size);
    });
  });

  /* ------------------------------------------------------------
   * 8. 口令显示/隐藏
   * ---------------------------------------------------------- */
  qsa('[data-password-toggle]').forEach(function (button) {
    var input = button.parentNode ? button.parentNode.querySelector('input') : null;
    if (!input) {
      return;
    }

    on(button, 'click', function (event) {
      event.preventDefault();
      var show = input.type === 'password';
      input.type = show ? 'text' : 'password';
      button.setAttribute('aria-label', show ? '隐藏口令' : '显示口令');
      button.setAttribute('title', show ? '隐藏口令' : '显示口令');
      var icon = button.querySelector('i');
      if (icon) {
        icon.className = show ? 'icon-eye-close' : 'icon-eye-open';
      }
    });
  });

  /* ------------------------------------------------------------
   * 9. 考试时间必填校验
   * 日期选择器把值写入隐藏字段，隐藏字段不参与浏览器必填校验。
   * ---------------------------------------------------------- */
  qsa('form[data-date-form]').forEach(function (form) {
    var hidden = form.querySelector('input[name="etime"]');
    var display = form.querySelector('#etime-display');
    var field = hidden ? hidden.closest('.field') : null;

    function clearDateError() {
      if (field) {
        field.classList.remove('has-error');
      }
    }

    on(form, 'input', clearDateError);

    on(form, 'submit', function (event) {
      if (!hidden || hidden.value) {
        clearDateError();
        return;
      }
      event.preventDefault();
      if (field) {
        field.classList.add('has-error');
      }
      if (display) {
        display.focus();
      }
    });
  });

  /* ------------------------------------------------------------
   * 10. 防重复提交（登录、上传等表单加 data-once）
   * ---------------------------------------------------------- */
  qsa('form[data-once]').forEach(function (form) {
    on(form, 'submit', function (event) {
      if (event.defaultPrevented) {
        return;
      }
      var button = form.querySelector('[type="submit"]');
      if (!button || button.disabled) {
        return;
      }

      window.setTimeout(function () {
        if (button.dataset.loading === '1') {
          return;
        }
        button.dataset.loading = '1';
        button.dataset.originalHtml = button.innerHTML;
        button.classList.add('is-loading');
        button.disabled = true;
        button.innerHTML = '<span class="spinner spinner--dark"></span>处理中…';
      }, 0);
    });
  });

  function resetLoadingButtons() {
    qsa('.btn.is-loading[data-loading="1"]').forEach(function (button) {
      if (button.dataset.originalHtml) {
        button.innerHTML = button.dataset.originalHtml;
      }
      button.classList.remove('is-loading');
      button.disabled = false;
      button.dataset.loading = '';
    });
  }

  on(window, 'pageshow', resetLoadingButtons);

  /* ------------------------------------------------------------
   * 11. 学生通知面板：无通知时隐藏（轮询会持续替换内容）
   * ---------------------------------------------------------- */
  var noticePanel = qs('.exam-notify');
  if (noticePanel) {
    var syncNoticePanel = function () {
      var empty = noticePanel.textContent.replace(/\s+/g, '') === '';
      noticePanel.classList.toggle('is-empty', empty);
    };
    syncNoticePanel();
    if (window.MutationObserver) {
      new MutationObserver(syncNoticePanel).observe(noticePanel, {
        childList: true,
        subtree: true,
        characterData: true
      });
    }
  }

  /* ------------------------------------------------------------
   * 12. 考试时间选择器（教师端页脚已加载插件）
   * ---------------------------------------------------------- */
  if (window.jQuery && window.jQuery.fn && window.jQuery.fn.datetimepicker) {
    var picker = window.jQuery('#datetimepicker');
    if (picker.length && !picker.data('datetimepicker')) {
      picker.datetimepicker({
        format: 'yyyy-mm-dd hh:ii',
        linkFormat: 'yyyy-mm-ddThh:ii:ss',
        autoclose: true,
        todayBtn: true,
        minuteStep: 10,
        minView: 0,
        pickerPosition: 'bottom-left',
        language: 'zh-CN'
      });
    }
  }

  /* ------------------------------------------------------------
   * 12. 初始化
   * ---------------------------------------------------------- */
  markActiveNavigation();
})();
