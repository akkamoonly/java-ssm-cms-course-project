(() => {
  const BASE = window.location.pathname.replace(/\/index\.html$/, '').replace(/\/$/, '');
  const state = {
    user: null,
    activeTab: 'reader',
    selectedCategoryId: null,
    categoryTree: [],
    authMode: 'login'
  };

  const LAB_NAMES = { 1: '机电类', 2: '其他类' };
  const STATUS_TEXT = {
    DRAFT: '草稿',
    IN_REVIEW: '待审核',
    RETURNED: '已退回',
    APPROVED: '已通过',
    PUBLISHED: '已发布',
    OFFLINE: '已下架'
  };

  const TAB_META = {
    reader: ['安全知识库与定向通报', '按实验室类别精准分发安全制度、培训指引与突发安全通报'],
    workbench: ['稿件与审核工作台', '作者起草修订提交，审核员退回/通过，CAS 并发保护与发布下架'],
    categories: ['内容分类管理', '多级分类维护与启停联动，停用后读者端实时隐藏'],
    users: ['账号与权限管理', '基于 Spring AOP 与 RBAC 的角色与实验室类别维护'],
    audit: ['操作审计日志追溯', '全链路记录操作者 ID 快照与微秒级 UTC 时间戳']
  };

  function toast(message, type = 'ok') {
    const stack = document.getElementById('toastStack');
    const el = document.createElement('div');
    el.className = `toast ${type}`;
    el.textContent = message;
    stack.appendChild(el);
    setTimeout(() => el.remove(), 3600);
  }

  async function api(method, path, body = null) {
    const opts = { method, credentials: 'same-origin', headers: {} };
    if (body !== null) {
      opts.headers['Content-Type'] = 'application/json';
      opts.body = JSON.stringify(body);
    }
    const res = await fetch(`${BASE}${path}`, opts);
    let json = null;
    try { json = await res.json(); } catch (_) {}
    return { status: res.status, ok: res.ok && json && json.code === 'OK', json };
  }

  function esc(str) {
    return String(str ?? '').replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
  }

  function hasPerm(perm) {
    return !!(state.user && Array.isArray(state.user.permissions) && state.user.permissions.includes(perm));
  }

  function openModal(id) { document.getElementById(id).classList.add('open'); }
  function closeModal(id) { document.getElementById(id).classList.remove('open'); }

  // 健康检查
  async function checkHealth() {
    const badge = document.getElementById('healthBadge');
    const text = document.getElementById('healthText');
    const h = await api('GET', '/api/health');
    const db = await api('GET', '/api/health/db');
    if (h.ok && db.ok) {
      badge.className = 'health-pill ok';
      text.textContent = '服务正常 · MySQL 就绪';
    } else if (h.ok) {
      badge.className = 'health-pill err';
      text.textContent = '应用存活 · MySQL 不可用 (503)';
    } else {
      badge.className = 'health-pill err';
      text.textContent = '服务未连接';
    }
  }

  // 当前用户状态
  async function loadCurrentUser() {
    const res = await api('GET', '/api/auth/me');
    state.user = res.ok ? res.json.data : null;
    renderUserBar();
  }

  function renderUserBar() {
    const bar = document.getElementById('userBar');
    if (!state.user) {
      bar.innerHTML = `
        <span class="user-pill muted">未登录（访客）</span>
        <button class="btn btn-primary btn-sm" id="openAuthBtn">登录 / 注册</button>
      `;
      document.getElementById('openAuthBtn').onclick = () => openModal('authModal');
      return;
    }
    const roles = (state.user.roles || []).map(r => r.name || r.code).join(' / ') || '读者';
    const lab = state.user.labTypeId ? (LAB_NAMES[state.user.labTypeId] || `类别#${state.user.labTypeId}`) : '未分配类别';
    bar.innerHTML = `
      <span class="user-pill">${esc(state.user.nickname || state.user.username)} · ${esc(roles)} · ${esc(lab)}</span>
      <button class="btn btn-outline btn-sm" id="logoutBtn">退出</button>
    `;
    document.getElementById('logoutBtn').onclick = async () => {
      await api('POST', '/api/auth/logout');
      state.user = null;
      toast('已退出登录');
      renderUserBar();
      refreshActiveTab();
    };
  }

  // 快速登录演示账号
  async function quickLogin(username) {
    const res = await api('POST', '/api/auth/login', { username, password: 'CncDemo2026!' });
    if (res.ok) {
      await loadCurrentUser();
      toast(`已切换登录：${username} (HTTP 200 OK)`);
      refreshActiveTab();
    } else {
      toast(`登录失败：${res.status} ${res.json?.code || ''} ${res.json?.message || ''}`, 'err');
    }
  }

  // 渲染分类树（读者端）
  async function loadReaderCategoryTree() {
    const res = await api('GET', '/api/categories/tree');
    const container = document.getElementById('readerCategoryTree');
    if (!res.ok) {
      container.innerHTML = '<div class="hint">分类树加载失败</div>';
      return;
    }
    state.categoryTree = res.json.data || [];
    container.innerHTML = renderTreeNodes(state.categoryTree);
    container.querySelectorAll('.tree-btn').forEach(btn => {
      btn.onclick = () => {
        state.selectedCategoryId = Number(btn.dataset.id);
        container.querySelectorAll('.tree-btn').forEach(b => b.classList.remove('active'));
        btn.classList.add('active');
        loadReaderArticles();
      };
    });
    populateCategorySelect();
  }

  function renderTreeNodes(nodes) {
    if (!nodes || !nodes.length) return '<div class="hint">暂无有效分类</div>';
    return nodes.map(n => `
      <div class="tree-node">
        <button class="tree-btn ${state.selectedCategoryId === n.id ? 'active' : ''}" data-id="${n.id}">
          <span>${esc(n.name)}</span>
          <span class="hint">#${n.id}</span>
        </button>
        ${n.children && n.children.length ? `<div class="tree-children">${renderTreeNodes(n.children)}</div>` : ''}
      </div>
    `).join('');
  }

  function flattenTree(nodes, depth = 0, out = []) {
    for (const n of nodes || []) {
      out.push({ id: n.id, label: `${'　'.repeat(depth)}${n.name} (#${n.id})` });
      flattenTree(n.children, depth + 1, out);
    }
    return out;
  }

  function populateCategorySelect() {
    const sel = document.getElementById('editCategoryId');
    const flat = flattenTree(state.categoryTree);
    sel.innerHTML = flat.map(item => `<option value="${item.id}">${esc(item.label)}</option>`).join('');
    if (flat.some(i => i.id === 106)) sel.value = '106';
  }

  // 读者端文章列表
  async function loadReaderArticles() {
    const container = document.getElementById('readerListContainer');
    const kw = document.getElementById('readerKeyword').value.trim();
    const params = new URLSearchParams({ page: '1', size: '20' });
    if (kw) params.set('keyword', kw);
    if (state.selectedCategoryId) params.set('categoryId', String(state.selectedCategoryId));

    const res = await api('GET', `/api/articles?${params.toString()}`);
    if (!res.ok) {
      container.innerHTML = `<div class="empty-state">${res.status} ${esc(res.json?.code || '')}：${esc(res.json?.message || '请先登录')}</div>`;
      return;
    }
    const items = res.json.data?.items || [];
    if (!items.length) {
      container.innerHTML = `<div class="empty-state">当前条件下没有可见的安全通报或制度（total: 0）</div>`;
      return;
    }
    container.innerHTML = items.map(a => `
      <article class="article-card" data-article-id="${a.id}">
        <div class="article-meta" style="margin-bottom:8px">
          <span class="badge ${a.visibility === 'LAB_TYPE' ? 'badge-lab' : 'badge-all'}">
            ${a.visibility === 'LAB_TYPE' ? `定向：${LAB_NAMES[a.targetLabTypeId] || '类别#' + a.targetLabTypeId}` : '全员可见'}
          </span>
          <span>文章 #${a.id} · 分类 #${a.categoryId}</span>
        </div>
        <h4>${esc(a.title)}</h4>
        <div class="article-snippet">${esc(a.body || '点击查看全文详情')}</div>
        <div class="article-meta">
          <span>作者 ID: ${a.authorId}</span>
          <span>${esc((a.publishedAt || a.updatedAt || '').replace('T', ' '))}</span>
        </div>
      </article>
    `).join('');
    container.querySelectorAll('.article-card').forEach(card => {
      card.onclick = () => viewReaderArticleDetail(card.dataset.articleId);
    });
  }

  async function viewReaderArticleDetail(id) {
    const res = await api('GET', `/api/articles/${id}`);
    if (!res.ok) {
      toast(`无法查看文章 #${id}：HTTP ${res.status} ${res.json?.code || ''} (${res.json?.message || ''})`, 'err');
      return;
    }
    const a = res.json.data;
    document.getElementById('detailTitle').textContent = a.title;
    document.getElementById('detailMeta').innerHTML = `
      <span>文章 ID：#${a.id}</span>
      <span>分类 ID：#${a.categoryId}</span>
      <span>范围：${a.visibility === 'LAB_TYPE' ? (LAB_NAMES[a.targetLabTypeId] || a.targetLabTypeId) : '全员'}</span>
      <span>发布时间 (UTC)：${esc(a.publishedAt || '-')}</span>
    `;
    document.getElementById('detailBody').textContent = a.body || '';
    openModal('articleDetailModal');
  }

  // 工作台（模块 C）
  async function loadWorkbench() {
    const tbody = document.getElementById('workbenchTableBody');
    const res = await api('GET', '/api/admin/articles?page=1&size=50');
    if (!res.ok) {
      tbody.innerHTML = `<tr><td colspan="6" class="empty-cell">HTTP ${res.status} ${esc(res.json?.code || '')}：${esc(res.json?.message || '请使用作者或审核员登录')}</td></tr>`;
      return;
    }
    const items = res.json.data?.items || [];
    if (!items.length) {
      tbody.innerHTML = '<tr><td colspan="6" class="empty-cell">暂无稿件，点击右上角“新建稿件草稿”开始</td></tr>';
      return;
    }
    tbody.innerHTML = items.map(a => {
      const st = a.status;
      const btns = [];
      if (st === 'DRAFT' || st === 'RETURNED') {
        btns.push(`<button class="btn btn-outline btn-xs" data-act="edit" data-id="${a.id}">编辑</button>`);
        btns.push(`<button class="btn btn-primary btn-xs" data-act="submit" data-id="${a.id}">提交审核</button>`);
      }
      if (st === 'IN_REVIEW') {
        btns.push(`<button class="btn btn-success btn-xs" data-act="approve" data-id="${a.id}">审核通过</button>`);
        btns.push(`<button class="btn btn-warning btn-xs" data-act="return" data-id="${a.id}">退回</button>`);
      }
      if (st === 'APPROVED') {
        btns.push(`<button class="btn btn-success btn-xs" data-act="publish" data-id="${a.id}">发布</button>`);
      }
      if (st === 'PUBLISHED') {
        btns.push(`<button class="btn btn-warning btn-xs" data-act="offline" data-id="${a.id}">下架</button>`);
      }
      if (st !== 'PUBLISHED') {
        btns.push(`<button class="btn btn-danger btn-xs" data-act="delete" data-id="${a.id}">删除</button>`);
      }
      return `
        <tr>
          <td>#${a.id}</td>
          <td><strong>${esc(a.title)}</strong></td>
          <td><span class="badge badge-${st.toLowerCase()}">${STATUS_TEXT[st] || st}</span></td>
          <td>${a.visibility === 'LAB_TYPE' ? `定向：${LAB_NAMES[a.targetLabTypeId] || a.targetLabTypeId}` : '全员'}</td>
          <td>#${a.categoryId}</td>
          <td><div class="btn-group">${btns.join('')}</div></td>
        </tr>
      `;
    }).join('');

    tbody.querySelectorAll('button[data-act]').forEach(btn => {
      btn.onclick = () => handleArticleAction(btn.dataset.act, Number(btn.dataset.id));
    });
  }

  async function handleArticleAction(act, id) {
    if (act === 'edit') {
      const res = await api('GET', `/api/admin/articles/${id}`);
      if (!res.ok) return toast(`获取稿件失败：${res.status} ${res.json?.message || ''}`, 'err');
      const a = res.json.data;
      document.getElementById('editorModalTitle').textContent = `编辑稿件 #${a.id}`;
      document.getElementById('editArticleId').value = a.id;
      document.getElementById('editTitle').value = a.title;
      document.getElementById('editCategoryId').value = String(a.categoryId);
      document.getElementById('editVisibility').value = a.visibility;
      document.getElementById('targetLabGroup').style.display = a.visibility === 'LAB_TYPE' ? '' : 'none';
      if (a.targetLabTypeId) document.getElementById('editTargetLabTypeId').value = String(a.targetLabTypeId);
      document.getElementById('editBody').value = a.body || '';
      openModal('articleEditorModal');
      return;
    }
    if (act === 'approve' || act === 'return') {
      document.getElementById('reviewArticleId').value = id;
      document.getElementById('reviewResult').value = act === 'approve' ? 'APPROVED' : 'RETURNED';
      document.getElementById('reviewModalTitle').textContent = act === 'approve' ? `审核通过 #${id}` : `退回稿件 #${id}`;
      document.getElementById('reviewReason').value = act === 'approve' ? '内容核查无误，同意发布。' : '请补充每日用电检查和指导教师在场要求。';
      openModal('reviewModal');
      return;
    }
    const map = {
      submit: ['POST', `/api/admin/articles/${id}/submit`, '已提交审核'],
      publish: ['POST', `/api/admin/articles/${id}/publish`, '已正式发布'],
      offline: ['POST', `/api/admin/articles/${id}/offline`, '已下架'],
      delete: ['DELETE', `/api/admin/articles/${id}`, '已逻辑删除']
    };
    const [method, url, okMsg] = map[act];
    const res = await api(method, url);
    if (res.ok) {
      toast(`#${id} ${okMsg} (HTTP 200 OK)`);
      loadWorkbench();
    } else {
      toast(`操作被拒绝：HTTP ${res.status} ${res.json?.code || ''} (${res.json?.message || ''})`, 'err');
    }
  }

  // 分类管理（模块 B）
  async function loadAdminCategories() {
    const tbody = document.getElementById('adminCategoryBody');
    const res = await api('GET', '/api/admin/categories');
    if (!res.ok) {
      tbody.innerHTML = `<tr><td colspan="6" class="empty-cell">HTTP ${res.status} ${esc(res.json?.code || '')}：${esc(res.json?.message || '需要管理员权限')}</td></tr>`;
      return;
    }
    const items = res.json.data || [];
    tbody.innerHTML = items.map(c => `
      <tr>
        <td>#${c.id}</td>
        <td>${c.parentId === 0 ? '根分类 (0)' : '#' + c.parentId}</td>
        <td><strong>${esc(c.name)}</strong></td>
        <td>${c.sortOrder}</td>
        <td><span class="badge ${c.enabled ? 'badge-published' : 'badge-returned'}">${c.enabled ? '已启用' : '已停用'}</span></td>
        <td>
          <div class="btn-group">
            <button class="btn ${c.enabled ? 'btn-warning' : 'btn-success'} btn-xs" data-toggle-cat="${c.id}" data-next="${!c.enabled}">
              ${c.enabled ? '停用' : '启用'}
            </button>
            <button class="btn btn-danger btn-xs" data-del-cat="${c.id}">删除</button>
          </div>
        </td>
      </tr>
    `).join('');

    tbody.querySelectorAll('button[data-toggle-cat]').forEach(btn => {
      btn.onclick = async () => {
        const id = btn.dataset.toggleCat;
        const enabled = btn.dataset.next === 'true';
        const r = await api('PUT', `/api/admin/categories/${id}/enabled`, { enabled });
        if (r.ok) {
          toast(`分类 #${id} 已${enabled ? '启用' : '停用'}（已写入审计）`);
          loadAdminCategories();
          loadReaderCategoryTree();
        } else {
          toast(`操作失败：HTTP ${r.status} ${r.json?.code || ''} ${r.json?.message || ''}`, 'err');
        }
      };
    });

    tbody.querySelectorAll('button[data-del-cat]').forEach(btn => {
      btn.onclick = async () => {
        const id = btn.dataset.delCat;
        const r = await api('DELETE', `/api/admin/categories/${id}`);
        if (r.ok) {
          toast(`分类 #${id} 已删除`);
          loadAdminCategories();
          loadReaderCategoryTree();
        } else {
          toast(`删除被拦截：HTTP ${r.status} ${r.json?.code || ''} (${r.json?.message || ''})`, 'err');
        }
      };
    });
  }

  // 用户管理（模块 A）
  async function loadAdminUsers() {
    const tbody = document.getElementById('adminUsersBody');
    const kw = document.getElementById('userKeyword').value.trim();
    const params = new URLSearchParams({ page: '1', size: '20' });
    if (kw) params.set('keyword', kw);
    const res = await api('GET', `/api/admin/users?${params.toString()}`);
    if (!res.ok) {
      tbody.innerHTML = `<tr><td colspan="6" class="empty-cell">HTTP ${res.status} ${esc(res.json?.code || '')}：${esc(res.json?.message || '需要管理员权限')}</td></tr>`;
      return;
    }
    const items = res.json.data?.items || [];
    tbody.innerHTML = items.map(u => `
      <tr>
        <td>#${u.id}</td>
        <td><strong>${esc(u.username)}</strong></td>
        <td>${esc(u.nickname)}</td>
        <td>${(u.roles || []).map(r => `<span class="badge badge-approved">${esc(r.name || r.code)}</span>`).join(' ') || '-'}</td>
        <td>
          <select class="input" style="padding:4px 8px;min-width:120px" data-user-lab="${u.id}">
            <option value="" ${!u.labTypeId ? 'selected' : ''}>未分配</option>
            <option value="1" ${u.labTypeId === 1 ? 'selected' : ''}>机电类 (1)</option>
            <option value="2" ${u.labTypeId === 2 ? 'selected' : ''}>其他类 (2)</option>
          </select>
        </td>
        <td><span class="badge ${u.enabled ? 'badge-published' : 'badge-returned'}">${u.enabled ? '启用' : '停用'}</span></td>
      </tr>
    `).join('');

    tbody.querySelectorAll('select[data-user-lab]').forEach(sel => {
      sel.onchange = async () => {
        const uid = sel.dataset.userLab;
        const labTypeId = sel.value ? Number(sel.value) : null;
        const r = await api('PUT', `/api/admin/users/${uid}/lab-type`, { labTypeId });
        if (r.ok) {
          toast(`用户 #${uid} 实验室类别已更新，即时生效`);
        } else {
          toast(`更新失败：HTTP ${r.status} ${r.json?.message || ''}`, 'err');
        }
      };
    });
  }

  // 操作审计日志（模块 D）
  async function loadAuditLogs() {
    const tbody = document.getElementById('auditTableBody');
    const action = document.getElementById('auditActionFilter').value;
    const actorId = document.getElementById('auditActorFilter').value.trim();
    const params = new URLSearchParams({ page: '1', size: '30' });
    if (action) params.set('action', action);
    if (actorId) params.set('actorId', actorId);

    const res = await api('GET', `/api/audit/logs?${params.toString()}`);
    if (!res.ok) {
      tbody.innerHTML = `<tr><td colspan="6" class="empty-cell">HTTP ${res.status} ${esc(res.json?.code || '')}：${esc(res.json?.message || '无权访问审计日志')}</td></tr>`;
      return;
    }
    const items = res.json.data?.items || [];
    if (!items.length) {
      tbody.innerHTML = '<tr><td colspan="6" class="empty-cell">暂无匹配的审计记录</td></tr>';
      return;
    }
    tbody.innerHTML = items.map(row => `
      <tr>
        <td>#${row.id}</td>
        <td>用户 #${row.actorId}</td>
        <td><span class="badge badge-approved">${esc(row.action)}</span></td>
        <td>${esc(row.targetType)} #${row.targetId}</td>
        <td><span class="badge ${row.result === 'SUCCESS' ? 'badge-success' : 'badge-failure'}">${esc(row.result)}</span></td>
        <td><code>${esc(row.occurredAt)}</code></td>
      </tr>
    `).join('');
  }

  function refreshActiveTab() {
    if (state.activeTab === 'reader') {
      loadReaderCategoryTree();
      loadReaderArticles();
    } else if (state.activeTab === 'workbench') {
      loadWorkbench();
    } else if (state.activeTab === 'categories') {
      loadAdminCategories();
    } else if (state.activeTab === 'users') {
      loadAdminUsers();
    } else if (state.activeTab === 'audit') {
      loadAuditLogs();
    }
  }

  // 绑定事件
  function bindEvents() {
    document.querySelectorAll('.nav-item').forEach(btn => {
      btn.onclick = () => {
        state.activeTab = btn.dataset.tab;
        document.querySelectorAll('.nav-item').forEach(b => b.classList.remove('active'));
        btn.classList.add('active');
        document.querySelectorAll('.tab-panel').forEach(p => p.classList.remove('active'));
        document.getElementById(`tab-${state.activeTab}`).classList.add('active');
        const [title, desc] = TAB_META[state.activeTab];
        document.getElementById('pageTitle').textContent = title;
        document.getElementById('pageDesc').textContent = desc;
        refreshActiveTab();
      };
    });

    document.querySelectorAll('[data-quick-login]').forEach(btn => {
      btn.onclick = () => quickLogin(btn.dataset.quickLogin);
    });

    document.querySelectorAll('[data-close-modal]').forEach(btn => {
      btn.onclick = () => closeModal(btn.dataset.closeModal);
    });

    document.querySelectorAll('.auth-tab').forEach(tab => {
      tab.onclick = () => {
        state.authMode = tab.dataset.authMode;
        document.querySelectorAll('.auth-tab').forEach(t => t.classList.remove('active'));
        tab.classList.add('active');
        document.getElementById('nicknameGroup').style.display = state.authMode === 'register' ? '' : 'none';
        document.getElementById('authSubmitBtn').textContent = state.authMode === 'register' ? '注册账号（默认读者）' : '立即登录';
      };
    });

    document.getElementById('authForm').onsubmit = async (e) => {
      e.preventDefault();
      const username = document.getElementById('authUsername').value.trim();
      const password = document.getElementById('authPassword').value;
      const nickname = document.getElementById('authNickname').value.trim();
      const endpoint = state.authMode === 'register' ? '/api/auth/register' : '/api/auth/login';
      const payload = state.authMode === 'register' ? { username, password, nickname: nickname || username } : { username, password };
      const res = await api('POST', endpoint, payload);
      if (res.ok) {
        closeModal('authModal');
        toast(state.authMode === 'register' ? '注册成功，请使用该账号登录' : `欢迎回来，${username}`);
        if (state.authMode === 'login') {
          await loadCurrentUser();
          refreshActiveTab();
        }
      } else {
        toast(`操作失败：HTTP ${res.status} ${res.json?.code || ''} (${res.json?.message || ''})`, 'err');
      }
    };

    document.getElementById('resetCategoryBtn').onclick = () => {
      state.selectedCategoryId = null;
      document.querySelectorAll('.tree-btn').forEach(b => b.classList.remove('active'));
      loadReaderArticles();
    };
    document.getElementById('readerSearchBtn').onclick = loadReaderArticles;
    document.getElementById('directArticleBtn').onclick = () => {
      const id = document.getElementById('directArticleId').value.trim();
      if (id) viewReaderArticleDetail(id);
    };

    document.getElementById('refreshWorkbenchBtn').onclick = loadWorkbench;
    document.getElementById('newArticleBtn').onclick = () => {
      document.getElementById('editorModalTitle').textContent = '新建稿件草稿';
      document.getElementById('editArticleId').value = '';
      document.getElementById('editTitle').value = '机电实验室数控机床安全自查通报';
      document.getElementById('editVisibility').value = 'LAB_TYPE';
      document.getElementById('targetLabGroup').style.display = '';
      document.getElementById('editTargetLabTypeId').value = '1';
      document.getElementById('editBody').value = '本周重点核查数控机床防护罩联锁、急停按钮及接地保护。';
      populateCategorySelect();
      openModal('articleEditorModal');
    };

    document.getElementById('editVisibility').onchange = (e) => {
      document.getElementById('targetLabGroup').style.display = e.target.value === 'LAB_TYPE' ? '' : 'none';
    };

    document.getElementById('articleForm').onsubmit = async (e) => {
      e.preventDefault();
      const id = document.getElementById('editArticleId').value;
      const visibility = document.getElementById('editVisibility').value;
      const payload = {
        title: document.getElementById('editTitle').value.trim(),
        body: document.getElementById('editBody').value.trim(),
        categoryId: Number(document.getElementById('editCategoryId').value),
        visibility,
        targetLabTypeId: visibility === 'LAB_TYPE' ? Number(document.getElementById('editTargetLabTypeId').value) : null
      };
      const res = id
        ? await api('PUT', `/api/admin/articles/${id}`, payload)
        : await api('POST', '/api/admin/articles', payload);
      if (res.ok) {
        closeModal('articleEditorModal');
        toast(id ? `稿件 #${id} 已更新` : `草稿 #${res.json.data.id} 创建成功`);
        loadWorkbench();
      } else {
        toast(`保存失败：HTTP ${res.status} ${res.json?.code || ''} (${res.json?.message || ''})`, 'err');
      }
    };

    document.getElementById('reviewForm').onsubmit = async (e) => {
      e.preventDefault();
      const id = document.getElementById('reviewArticleId').value;
      const result = document.getElementById('reviewResult').value;
      const reason = document.getElementById('reviewReason').value.trim();
      const res = await api('POST', `/api/admin/articles/${id}/review`, { result, reason });
      if (res.ok) {
        closeModal('reviewModal');
        toast(`稿件 #${id} 审核结果：${result}`);
        loadWorkbench();
      } else {
        toast(`审核被拒绝：HTTP ${res.status} ${res.json?.code || ''} (${res.json?.message || ''})`, 'err');
      }
    };

    document.getElementById('refreshCategoriesBtn').onclick = loadAdminCategories;
    document.getElementById('newCategoryBtn').onclick = () => openModal('categoryModal');
    document.getElementById('categoryForm').onsubmit = async (e) => {
      e.preventDefault();
      const payload = {
        parentId: Number(document.getElementById('catParentId').value),
        name: document.getElementById('catName').value.trim(),
        sortOrder: Number(document.getElementById('catSortOrder').value)
      };
      const res = await api('POST', '/api/admin/categories', payload);
      if (res.ok) {
        closeModal('categoryModal');
        document.getElementById('catName').value = '';
        toast(`分类创建成功 (#${res.json.data.id})`);
        loadAdminCategories();
        loadReaderCategoryTree();
      } else {
        toast(`创建失败：HTTP ${res.status} ${res.json?.code || ''} (${res.json?.message || ''})`, 'err');
      }
    };

    document.getElementById('searchUsersBtn').onclick = loadAdminUsers;
    document.getElementById('searchAuditBtn').onclick = loadAuditLogs;
  }

  async function init() {
    bindEvents();
    await checkHealth();
    await loadCurrentUser();
    await loadReaderCategoryTree();
    await loadReaderArticles();
  }

  init();
})();
