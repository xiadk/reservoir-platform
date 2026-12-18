/* ============================================================
   app.js — 交互逻辑
   ============================================================ */
(function () {
  'use strict';

  const $ = (s, r = document) => r.querySelector(s);
  const $$ = (s, r = document) => Array.from(r.querySelectorAll(s));
  const esc = (v) => String(v ?? '').replace(/[&<>"']/g, c => ({ '&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;' }[c]));

  let state = loadState();
  let currentReservoir = null;
  let currentCategory = 'phytoplankton';
  let lastFocused = null;
  const filters = { year: '', period: '', site: '', q: '' };

  /* ---------- Toast ---------- */
  function toast(msg, type = '') {
    const el = document.createElement('div');
    el.className = 'toast ' + type;
    el.textContent = msg;
    $('#toast-wrap').appendChild(el);
    setTimeout(() => { el.style.opacity = '0'; el.style.transition = 'opacity .3s'; setTimeout(() => el.remove(), 300); }, 2600);
  }

  /* ---------- 登录门 ---------- */
  function syncUserChip() {
    const name = LocalAuth.currentUser() || '';
    $$('.user-name').forEach(el => { el.textContent = name; });
  }

  function enterApp() {
    syncUserChip();
    renderCoverStats();
    showView('view-cover');
  }

  function doLogout() {
    LocalAuth.logout();
    LocalAuth.resetForm();
    showView('view-login');
  }

  /* ---------- 视图切换 ---------- */
  function showView(id) {
    $$('.view').forEach(v => {
      const active = v.id === id;
      v.hidden = !active;
      v.classList.toggle('is-active', active);
    });
    window.scrollTo(0, 0);
  }

  /* ---------- 封面统计 ---------- */
  function renderCoverStats() {
    const recs = state.records;
    const years = [...new Set(recs.map(r => r.year))].sort();
    const span = years.length ? `${years[0]}–${years[years.length - 1]}` : '—';
    const stats = [
      { num: RESERVOIRS.length, label: '入库水库（座）' },
      { num: recs.length.toLocaleString(), label: '调查记录（条）' },
      { num: years.length, label: '覆盖年份（年）' },
      { num: span, label: '年份跨度' },
    ];
    $('#stats-strip').innerHTML = stats.map(s =>
      `<div class="stat"><span class="stat-num">${esc(s.num)}</span><span class="stat-label">${esc(s.label)}</span></div>`).join('');

    const demoCount = recs.filter(r => r._demo).length;
    $('#sample-note').textContent = state.isDemo
      ? `当前含 ${demoCount.toLocaleString()} 条示例数据，供演示筛选与导出。可在水库名录页「清空示例」后导入你的真实数据。`
      : '数据保存在本机浏览器，建议定期「导出备份」。';
  }

  /* ---------- 水库列表 ---------- */
  function renderBasinFilter() {
    const basins = [...new Set(RESERVOIRS.map(r => r.basin))];
    $('#basin-filter').innerHTML = '<option value="">全部流域</option>' +
      basins.map(b => `<option value="${esc(b)}">${esc(b)}</option>`).join('');
  }

  function renderLibrary() {
    const q = $('#reservoir-search').value.trim().toLowerCase();
    const basin = $('#basin-filter').value;
    const list = RESERVOIRS.filter(r =>
      (!q || r.name.toLowerCase().includes(q) || r.basin.toLowerCase().includes(q)) &&
      (!basin || r.basin === basin));

    $('#library-count').textContent = `共 ${list.length} 座水库`;
    $('#library-empty').hidden = list.length > 0;

    $('#reservoir-grid').innerHTML = list.map(r => {
      const rs = state.records.filter(x => x.reservoirId === r.id);
      const yrs = [...new Set(rs.map(x => x.year))].sort();
      const span = yrs.length ? `${yrs[0]}–${yrs[yrs.length - 1]}` : '暂无数据';
      return `<button class="reservoir-card" data-reservoir="${r.id}" aria-label="查看 ${esc(r.name)} 的数据">
        ${rs.some(x=>x._demo) ? '<span class="badge-demo">含示例</span>' : ''}
        <div class="rc-top">
          <span class="rc-icon"><svg aria-hidden="true"><use href="#i-reservoir"></use></svg></span>
          <div><h3 class="rc-name">${esc(r.name)}</h3>
            <span class="rc-basin"><svg aria-hidden="true"><use href="#i-location"></use></svg>${esc(r.basin)}</span></div>
        </div>
        <div class="rc-meta">
          <span><b>${rs.length}</b> 条记录</span>
          <span><b>${CATEGORY_IDS.length}</b> 类数据</span>
          <span>${esc(span)}</span>
        </div>
        <span class="rc-arrow"><svg aria-hidden="true"><use href="#i-arrow"></use></svg></span>
      </button>`;
    }).join('');
  }

  /* ---------- 详情浮层 ---------- */
  function openDetail(reservoirId) {
    currentReservoir = RESERVOIRS.find(r => r.id === reservoirId);
    if (!currentReservoir) return;
    lastFocused = document.activeElement;
    currentCategory = CATEGORY_IDS[0];
    resetFilters();
    $('#detail-title').textContent = currentReservoir.name;
    $('#detail-sub').innerHTML = `<svg class="icon" aria-hidden="true" style="width:14px;height:14px"><use href="#i-location"></use></svg>${esc(currentReservoir.basin)} · 历年调查数据`;

    buildTabs();
    buildDetailFilterOptions();
    $('#detail-overlay').hidden = false;
    document.body.style.overflow = 'hidden';
    renderTable();
    $('#btn-close-detail').focus();
  }

  function closeDetail() {
    $('#detail-overlay').hidden = true;
    document.body.style.overflow = '';
    if (lastFocused && lastFocused.focus) lastFocused.focus();
  }

  function buildTabs() {
    const tabs = $('#category-tabs');
    tabs.innerHTML = CATEGORY_IDS.map(id => {
      const meta = CATEGORY_META[id];
      const count = state.records.filter(r => r.reservoirId === currentReservoir.id && r.category === id).length;
      return `<button class="tab" role="tab" id="tab-${id}" aria-controls="data-table" aria-selected="${id === currentCategory}" data-cat="${id}" tabindex="${id === currentCategory ? '0' : '-1'}">
        <svg aria-hidden="true"><use href="#${meta.icon}"></use></svg>${meta.label}<span class="tab-count">${count}</span></button>`;
    }).join('');
  }

  function buildDetailFilterOptions() {
    const rs = state.records.filter(r => r.reservoirId === currentReservoir.id && r.category === currentCategory);
    const years = [...new Set(rs.map(r => r.year))].sort((a, b) => b - a);
    const sites = [...new Set(rs.map(r => r.site))].sort();
    $('#year-filter').innerHTML = '<option value="">全部年份</option>' + years.map(y => `<option value="${y}">${y} 年</option>`).join('');
    $('#site-filter').innerHTML = '<option value="">全部点位</option>' + sites.map(s => `<option value="${esc(s)}">${esc(s)}</option>`).join('');
  }

  function resetFilters() {
    filters.year = filters.period = filters.site = filters.q = '';
    $('#year-filter').value = ''; $('#period-filter').value = '';
    $('#site-filter').value = ''; $('#row-search').value = '';
  }

  function getFilteredRows() {
    return state.records.filter(r =>
      r.reservoirId === currentReservoir.id &&
      r.category === currentCategory &&
      (!filters.year || String(r.year) === filters.year) &&
      (!filters.period || r.period === filters.period) &&
      (!filters.site || r.site === filters.site) &&
      (!filters.q || Object.values(r).some(v => String(v ?? '').toLowerCase().includes(filters.q)))
    );
  }

  function renderTable() {
    const meta = CATEGORY_META[currentCategory];
    const rows = getFilteredRows();
    const cols = meta.columns;

    $('#table-caption').textContent = `${currentReservoir.name} ${meta.label} 数据（共 ${rows.length} 条）`;

    const thead = `<tr>${cols.map((c, i) =>
      `<th scope="col" ${i === 0 ? 'class="sticky-col"' : ''}>${esc(c.label)}</th>`).join('')}<th scope="col">操作</th></tr>`;

    const tbody = rows.map(r => `<tr>${cols.map((c, i) => {
      let cell;
      if (c.key === 'period') {
        const wet = r.period === '丰水期';
        cell = `<span class="period-tag ${wet ? 'wet' : 'dry'}"><span class="dot"></span>${esc(r.period)}</span>`;
      } else {
        const v = r[c.key] ?? '';
        cell = esc(v);
      }
      const cls = c.type === 'num' ? 'num' : '';
      return `<td class="${cls}">${cell}</td>`;
    }).join('')}<td><button class="row-action" data-del="${esc(r.id)}" aria-label="删除该记录"><svg aria-hidden="true"><use href="#i-trash"></use></svg></button></td></tr>`).join('');

    $('#data-table thead').innerHTML = thead;
    $('#data-table tbody').innerHTML = tbody;
    $('#table-empty').hidden = rows.length > 0;
    $('#data-table').hidden = rows.length === 0;

    $('#table-count').textContent = `显示 ${rows.length} 条记录${rows.length < state.records.filter(r => r.reservoirId === currentReservoir.id && r.category === currentCategory).length ? '（已筛选）' : ''}`;

    // 统计卡
    let statDefs = [
      { label: '记录数', value: rows.length },
      { label: '参与点位', value: new Set(rows.map(r => r.site)).size },
    ];
    if (['phytoplankton','zooplankton','fish'].includes(currentCategory)) {
      statDefs.push(
        { label: '总数量（尾）', value: rows.reduce((s, r) => s + (Number(r.totalCount) || 0), 0).toLocaleString() },
        { label: '总生物量(g)', value: rows.reduce((s, r) => s + (Number(r.totalBiomass) || 0), 0).toFixed(1) }
      );
    } else {
      statDefs.push(
        { label: '年份跨度', value: rows.length ? `${Math.min(...rows.map(r=>r.year))}–${Math.max(...rows.map(r=>r.year))}` : '—' },
        { label: '水期数', value: new Set(rows.map(r => r.period)).size }
      );
    }
    $('#mini-stats').innerHTML = statDefs.map(s =>
      `<div class="mini-stat"><div class="mini-stat-label">${esc(s.label)}</div><div class="mini-stat-value">${esc(s.value)}</div></div>`).join('');
  }

  /* ---------- Tab 键盘与切换 ---------- */
  function selectCategory(id, focus = false) {
    currentCategory = id;
    resetFilters();
    buildTabs();
    buildDetailFilterOptions();
    renderTable();
    if (focus) { const t = $(`#tab-${id}`); if (t) t.focus(); }
  }

  /* ---------- Excel 导出 ---------- */
  function exportExcel() {
    const meta = CATEGORY_META[currentCategory];
    const rows = getFilteredRows();
    if (!rows.length) { toast('当前筛选没有数据可导出', 'error'); return; }
    const cols = meta.columns;
    const header = cols.map(c => c.label);
    const data = rows.map(r => cols.map(c => r[c.key] ?? ''));
    const aoa = [header, ...data];
    const ws = XLSX.utils.aoa_to_sheet(aoa);
    ws['!cols'] = header.map(h => ({ wch: Math.max(12, h.length * 2 + 2) }));
    const wb = XLSX.utils.book_new();
    XLSX.utils.book_append_sheet(wb, ws, meta.label);
    const stamp = new Date().toISOString().slice(0, 10);
    const name = `${currentReservoir.name}_${meta.label}_${filters.year || '全部年份'}_${filters.period || '全部水期'}_${stamp}.xlsx`.replace(/[\\/:*?"<>|]/g, '_');
    XLSX.writeFile(wb, name);
    toast(`已导出 ${rows.length} 条记录为 Excel`, 'success');
  }

  /* ---------- Excel 导入 ---------- */
  function importExcel(file) {
    const reader = new FileReader();
    reader.onload = (e) => {
      try {
        const wb = XLSX.read(new Uint8Array(e.target.result), { type: 'array', cellDates: true });
        const ws = wb.Sheets[wb.SheetNames[0]];
        const json = XLSX.utils.sheet_to_json(ws, { defval: '' });
        if (!json.length) { toast('Excel 中没有可导入的数据行', 'error'); return; }

        const meta = CATEGORY_META[currentCategory];
        const labelToKey = {};
        meta.columns.forEach(c => { labelToKey[c.label] = c.key; labelToKey[c.key] = c.key; });
        const norm = s => String(s).replace(/\s/g, '').replace(/[（）()]/g, m => m === '（' || m === '(' ? '(' : ')');

        let added = 0;
        json.forEach((row, idx) => {
          const rec = { id: `imp-${Date.now()}-${idx}-${Math.random().toString(36).slice(2,6)}`,
            reservoirId: currentReservoir.id, category: currentCategory, _demo: false };
          Object.keys(row).forEach(h => {
            const key = labelToKey[norm(h)] || labelToKey[h.trim()];
            if (key) {
              let v = row[h];
              if (v instanceof Date) v = v.toISOString().slice(0, 10);
              rec[key] = v;
            }
          });
          // 补全与推导
          rec.basin = rec.basin || currentReservoir.basin;
          rec.sampleDate = rec.sampleDate || new Date().toISOString().slice(0, 10);
          const d = String(rec.sampleDate);
          rec.year = Number(rec.year) || (d.match(/^\d{4}/) ? Number(d.slice(0, 4)) : new Date().getFullYear());
          rec.period = rec.period || '丰水期';
          rec.site = rec.site || '未标注';
          rec.seq = rec.seq || idx + 1;
          state.records.push(rec);
          added++;
        });

        state.isDemo = state.records.some(r => r._demo);
        saveState(state);
        buildTabs(); buildDetailFilterOptions(); renderTable(); renderCoverStats();
        toast(`成功导入 ${added} 条记录`, 'success');
      } catch (err) {
        console.error(err);
        toast('Excel 解析失败，请检查文件格式', 'error');
      }
    };
    reader.readAsArrayBuffer(file);
  }

  /* ---------- 备份 / 恢复 / 清空示例 ---------- */
  function exportBackup() {
    const blob = new Blob([JSON.stringify(state, null, 2)], { type: 'application/json' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url; a.download = `深圳水库生物数据备份_${new Date().toISOString().slice(0,10)}.json`;
    a.click(); URL.revokeObjectURL(url);
    toast('备份已导出', 'success');
  }

  function restoreBackup(file) {
    const reader = new FileReader();
    reader.onload = (e) => {
      try {
        const parsed = JSON.parse(e.target.result);
        if (!parsed || !Array.isArray(parsed.records)) throw new Error('bad format');
        if (!confirm(`将用备份中的 ${parsed.records.length} 条记录替换当前数据，确定继续？`)) return;
        state = parsed;
        saveState(state); renderCoverStats(); renderLibrary();
        toast('备份已恢复', 'success');
      } catch (err) { toast('备份文件格式不正确', 'error'); }
    };
    reader.readAsText(file);
  }

  function clearDemo() {
    const n = state.records.filter(r => r._demo).length;
    if (!n) { toast('当前没有示例数据', 'info'); return; }
    if (!confirm(`将删除 ${n} 条示例数据（你自己导入/新增的记录会保留），确定继续？`)) return;
    state.records = state.records.filter(r => !r._demo);
    state.isDemo = false;
    saveState(state); renderCoverStats(); renderLibrary();
    if (currentReservoir) { buildTabs(); buildDetailFilterOptions(); renderTable(); }
    toast(`已清空 ${n} 条示例数据`, 'success');
  }

  /* ---------- 新增 / 删除记录 ---------- */
  function openRecordForm() {
    lastFocused = document.activeElement;
    const meta = CATEGORY_META[currentCategory];
    const commonFixed = { sampleDate: new Date().toISOString().slice(0,10), basin: currentReservoir.basin, period: '丰水期', site: SITES[0], seq: state.records.filter(r => r.reservoirId === currentReservoir.id && r.category === currentCategory).length + 1 };
    const html = meta.columns.map(c => {
      const val = commonFixed[c.key] ?? '';
      let input;
      if (c.key === 'period') input = `<select name="${c.key}">${PERIODS.map(p => `<option ${p === val ? 'selected' : ''}>${p}</option>`).join('')}</select>`;
      else if (c.key === 'site') input = `<select name="${c.key}">${SITES.map(s => `<option ${s === val ? 'selected' : ''}>${esc(s)}</option>`).join('')}</select>`;
      else if (c.type === 'num') input = `<input type="number" step="any" name="${c.key}" value="${esc(val)}">`;
      else if (c.type === 'date') input = `<input type="date" name="${c.key}" value="${esc(val)}" required>`;
      else input = `<input type="text" name="${c.key}" value="${esc(val)}">`;
      return `<div class="form-field"><label>${esc(c.label)}${c.type === 'date' ? ' <span class="req">*</span>' : ''}</label>${input}</div>`;
    }).join('');
    $('#record-fields').innerHTML = html;
    $('#record-title').textContent = `新增记录 — ${meta.label}`;
    $('#record-overlay').hidden = false;
    document.body.style.overflow = 'hidden';
    $('#record-fields input').focus();
  }

  function closeRecordForm() {
    $('#record-overlay').hidden = true;
    document.body.style.overflow = $('#detail-overlay').hidden ? '' : 'hidden';
    if (lastFocused && lastFocused.focus) lastFocused.focus();
  }

  function submitRecord(e) {
    e.preventDefault();
    const form = e.target;
    const fd = new FormData(form);
    const rec = { id: `manual-${Date.now()}-${Math.random().toString(36).slice(2,6)}`,
      reservoirId: currentReservoir.id, category: currentCategory, _demo: false };
    for (const [k, v] of fd.entries()) rec[k] = v;
    rec.year = Number(String(rec.sampleDate).slice(0,4)) || new Date().getFullYear();
    state.records.push(rec);
    state.isDemo = state.records.some(r => r._demo);
    saveState(state);
    closeRecordForm();
    buildTabs(); buildDetailFilterOptions(); renderTable(); renderCoverStats();
    toast('记录已保存', 'success');
  }

  function deleteRecord(id) {
    if (!confirm('确定删除这条记录？此操作不可撤销。')) return;
    state.records = state.records.filter(r => r.id !== id);
    state.isDemo = state.records.some(r => r._demo);
    saveState(state);
    buildTabs(); buildDetailFilterOptions(); renderTable(); renderCoverStats(); renderLibrary();
    toast('记录已删除', 'success');
  }

  /* ---------- 事件绑定 ---------- */
  function bind() {
    $$('[data-go-library]').forEach(b => b.addEventListener('click', () => { renderLibrary(); showView('view-library'); }));
    $$('[data-go-cover]').forEach(b => b.addEventListener('click', () => { renderCoverStats(); showView('view-cover'); }));

    $('#reservoir-search').addEventListener('input', renderLibrary);
    $('#basin-filter').addEventListener('change', renderLibrary);
    $('#reservoir-grid').addEventListener('click', e => {
      const card = e.target.closest('[data-reservoir]');
      if (card) openDetail(card.dataset.reservoir);
    });

    $('#category-tabs').addEventListener('click', e => {
      const tab = e.target.closest('[data-cat]');
      if (tab) selectCategory(tab.dataset.cat);
    });
    $('#category-tabs').addEventListener('keydown', e => {
      if (!['ArrowLeft','ArrowRight'].includes(e.key)) return;
      e.preventDefault();
      const i = CATEGORY_IDS.indexOf(currentCategory);
      const next = e.key === 'ArrowRight' ? (i + 1) % CATEGORY_IDS.length : (i - 1 + CATEGORY_IDS.length) % CATEGORY_IDS.length;
      selectCategory(CATEGORY_IDS[next], true);
    });

    $('#year-filter').addEventListener('change', e => { filters.year = e.target.value; renderTable(); });
    $('#period-filter').addEventListener('change', e => { filters.period = e.target.value; renderTable(); });
    $('#site-filter').addEventListener('change', e => { filters.site = e.target.value; renderTable(); });
    $('#row-search').addEventListener('input', e => { filters.q = e.target.value.trim().toLowerCase(); renderTable(); });
    $('#btn-reset-filter').addEventListener('click', () => { resetFilters(); renderTable(); });

    $('#btn-export-excel').addEventListener('click', exportExcel);
    $('#btn-import-excel').addEventListener('click', () => $('#excel-file').click());
    $('#excel-file').addEventListener('change', e => { if (e.target.files[0]) importExcel(e.target.files[0]); e.target.value = ''; });
    $('#btn-add-record').addEventListener('click', openRecordForm);
    $('#data-table tbody').addEventListener('click', e => {
      const btn = e.target.closest('[data-del]');
      if (btn) deleteRecord(btn.dataset.del);
    });

    $('#btn-close-detail').addEventListener('click', closeDetail);
    $('#detail-overlay').addEventListener('mousedown', e => { if (e.target === $('#detail-overlay')) closeDetail(); });
    $('#btn-close-record').addEventListener('click', closeRecordForm);
    $('#btn-cancel-record').addEventListener('click', closeRecordForm);
    $('#record-overlay').addEventListener('mousedown', e => { if (e.target === $('#record-overlay')) closeRecordForm(); });
    $('#record-form').addEventListener('submit', submitRecord);

    $('#btn-backup').addEventListener('click', exportBackup);
    $('#btn-restore').addEventListener('click', () => $('#backup-file').click());
    $('#backup-file').addEventListener('change', e => { if (e.target.files[0]) restoreBackup(e.target.files[0]); e.target.value = ''; });
    $('#btn-clear-demo').addEventListener('click', clearDemo);
    $('#btn-import-cover').addEventListener('click', () => { renderLibrary(); showView('view-library'); toast('请选择水库后，在详情中导入 Excel', 'info'); });
    $$('[data-logout]').forEach(b => b.addEventListener('click', doLogout));

    document.addEventListener('keydown', e => {
      if (e.key !== 'Escape') return;
      if (!$('#record-overlay').hidden) closeRecordForm();
      else if (!$('#detail-overlay').hidden) closeDetail();
    });
  }

  /* ---------- 启动 ---------- */
  function init() {
    saveState(state);
    renderBasinFilter();
    renderCoverStats();
    bind();
    LocalAuth.init({ onLogin: enterApp });
    if (LocalAuth.isLoggedIn()) enterApp();
    else showView('view-login');
  }
  init();
})();
