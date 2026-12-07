/* ===== 韧锂智电 MES 前端逻辑 ===== */
'use strict';

const state = {
    user: null,
    route: 'dashboard',
    cache: {},
    orderFilter: { status: '', keyword: '' },
    equipFilter: { category: '', status: '', keyword: '' },
    qualityFilter: { type: '', keyword: '' },
};

const ROUTES = {
    dashboard: { title: '运营看板', sub: '项目运营绩效指标实时监控' },
    orders: { title: '生产工单', sub: '工单派发、在制品跟踪与报工' },
    trace: { title: '电芯追溯', sub: '一电芯一码 · 十道工序全生命周期履历' },
    equipment: { title: '设备管理', sub: '关键工艺设备台账与 OEE 分析' },
    quality: { title: '质量检验', sub: 'IQC / IPQC / FQC 检验与一次交验合格率' },
    materials: { title: '物料库存', sub: '关键材料库存、周转天数与出入库' },
    products: { title: '产品型号', sub: '产品矩阵与规格参数' },
    users: { title: '用户管理', sub: '系统账号与角色权限' },
};

/* ================= 基础工具 ================= */
const $ = (sel, root = document) => root.querySelector(sel);
const $$ = (sel, root = document) => Array.from(root.querySelectorAll(sel));

function esc(str) {
    if (str === null || str === undefined) return '';
    return String(str).replace(/[&<>"']/g, c => ({
        '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'
    }[c]));
}

function fmtInt(n) {
    const v = Number(n || 0);
    return v.toLocaleString('zh-CN');
}

function fmtNum(n, digits = 1) {
    const v = Number(n || 0);
    return v.toFixed(digits).replace(/\.0+$/, '');
}

function tag(text, cls) {
    return `<span class="tag ${cls || 'tag-gray'}">${esc(text)}</span>`;
}

function orderTag(status) {
    const map = { '待派发': 'tag-gray', '已派发': 'tag-blue', '生产中': 'tag-orange', '已完成': 'tag-green', '已关闭': 'tag-gray' };
    return tag(status, map[status] || 'tag-gray');
}

function equipTag(status) {
    const map = { '运行': 'tag-green', '待机': 'tag-blue', '保养': 'tag-orange', '故障': 'tag-red' };
    return tag(status, map[status] || 'tag-gray');
}

function resultTag(result) {
    return tag(result, result === '合格' ? 'tag-green' : 'tag-red');
}

function typeTag(type) {
    const map = { IQC: 'tag-purple', IPQC: 'tag-cyan', FQC: 'tag-blue' };
    return tag(type, map[type] || 'tag-gray');
}

/* ================= 请求封装 ================= */
async function api(path, options = {}) {
    const { method = 'GET', body } = options;
    const res = await fetch(path, {
        method,
        headers: body ? { 'Content-Type': 'application/json' } : {},
        body: body ? JSON.stringify(body) : undefined,
        credentials: 'same-origin',
    });
    if (res.status === 401) {
        state.user = null;
        showLogin();
        throw new Error('登录已失效，请重新登录');
    }
    let payload = null;
    try {
        payload = await res.json();
    } catch (e) { /* ignore */ }
    if (!res.ok) {
        throw new Error((payload && payload.message) || `请求失败（${res.status}）`);
    }
    if (payload && payload.code !== 200) {
        throw new Error(payload.message || '请求失败');
    }
    return payload ? payload.data : null;
}

/* ================= Toast / Modal ================= */
function toast(message, type = '') {
    const root = $('#toast-root');
    const node = document.createElement('div');
    node.className = 'toast ' + type;
    node.textContent = message;
    root.appendChild(node);
    setTimeout(() => {
        node.style.transition = 'opacity .25s';
        node.style.opacity = '0';
        setTimeout(() => node.remove(), 260);
    }, 2400);
}

function closeModal() {
    $('#modal-root').innerHTML = '';
}

function openFormModal(config) {
    const { title, fields, values = {}, submitText = '保 存', onSubmit, width } = config;
    const fieldHtml = fields.map(f => {
        const value = values[f.name] === null || values[f.name] === undefined ? '' : values[f.name];
        let control;
        if (f.type === 'select') {
            const opts = (f.options || []).map(o =>
                `<option value="${esc(o.value)}" ${String(o.value) === String(value) ? 'selected' : ''}>${esc(o.label)}</option>`
            ).join('');
            control = `<select class="select" name="${f.name}">${f.placeholder ? `<option value="">${esc(f.placeholder)}</option>` : ''}${opts}</select>`;
        } else if (f.type === 'textarea') {
            control = `<textarea class="textarea" name="${f.name}" placeholder="${esc(f.placeholder || '')}">${esc(value)}</textarea>`;
        } else {
            control = `<input class="input" type="${f.type || 'text'}" name="${f.name}" value="${esc(value)}"
                       placeholder="${esc(f.placeholder || '')}" ${f.step ? `step="${f.step}"` : ''} ${f.min !== undefined ? `min="${f.min}"` : ''}
                       ${f.readonly ? 'readonly style="background:#f1f5f9;color:#94a3b8"' : ''}>`;
        }
        return `<div class="form-item ${f.full ? 'full' : ''}">
                    <label class="${f.required ? 'req' : ''}">${esc(f.label)}</label>
                    ${control}
                </div>`;
    }).join('');

    $('#modal-root').innerHTML = `
        <div class="modal-mask" data-close="1">
            <div class="modal" style="${width ? `width:${width}px` : ''}">
                <div class="modal-head">
                    <div class="modal-title">${esc(title)}</div>
                    <button class="modal-close" data-close="1">×</button>
                </div>
                <form id="modal-form">
                    <div class="modal-body"><div class="form-grid">${fieldHtml}</div></div>
                    <div class="modal-foot">
                        <button type="button" class="btn" data-close="1">取 消</button>
                        <button type="submit" class="btn btn-primary">${esc(submitText)}</button>
                    </div>
                </form>
            </div>
        </div>`;

    $$('#modal-root [data-close]').forEach(n => n.addEventListener('click', e => {
        if (e.target === n) closeModal();
    }));

    $('#modal-form').addEventListener('submit', async e => {
        e.preventDefault();
        const form = new FormData(e.target);
        const data = {};
        fields.forEach(f => {
            let v = form.get(f.name);
            if (v === null) v = '';
            if (f.type === 'number' && v !== '') v = Number(v);
            data[f.name] = v === '' ? null : v;
        });
        try {
            await onSubmit(data);
            closeModal();
        } catch (err) {
            toast(err.message, 'err');
        }
    });
}

/* ================= 图表（纯 SVG） ================= */
function chartEmpty(text = '暂无数据') {
    return `<div class="empty">${esc(text)}</div>`;
}

function barChart(data, opts = {}) {
    if (!data || !data.length) return chartEmpty();
    const w = 560, h = opts.height || 210;
    const padL = 34, padR = 10, padT = 22, padB = 28;
    const innerW = w - padL - padR;
    const innerH = h - padT - padB;
    const max = Math.max(...data.map(d => Number(d.value) || 0), 1);
    const slot = innerW / data.length;
    const barW = Math.min(34, slot * 0.46);
    const color = opts.color || '#0ea5e9';

    let grid = '';
    for (let i = 0; i <= 3; i++) {
        const y = padT + innerH * i / 3;
        const val = max * (3 - i) / 3;
        grid += `<line x1="${padL}" y1="${y}" x2="${w - padR}" y2="${y}" stroke="#eef2f8" stroke-width="1"/>`;
        grid += `<text x="${padL - 8}" y="${y + 3.5}" font-size="9" fill="#9aa8c0" text-anchor="end">${Math.round(val)}</text>`;
    }

    const bars = data.map((d, i) => {
        const value = Number(d.value) || 0;
        const bh = value === 0 ? 0 : Math.max(3, innerH * value / max);
        const x = padL + slot * i + (slot - barW) / 2;
        const y = padT + innerH - bh;
        return `<rect x="${x}" y="${y}" width="${barW}" height="${bh}" rx="4" fill="${color}" opacity=".92"/>
                <text x="${x + barW / 2}" y="${y - 6}" font-size="9.5" fill="#5b6b86" text-anchor="middle">${value}</text>
                <text x="${x + barW / 2}" y="${h - 9}" font-size="9.5" fill="#8b98b0" text-anchor="middle">${esc(d.date || '')}</text>`;
    }).join('');

    return `<div class="chart"><svg viewBox="0 0 ${w} ${h}">${grid}${bars}</svg></div>`;
}

function lineChart(data, opts = {}) {
    if (!data || !data.length) return chartEmpty();
    const w = 560, h = opts.height || 210;
    const padL = 38, padR = 14, padT = 20, padB = 28;
    const innerW = w - padL - padR;
    const innerH = h - padT - padB;
    const values = data.map(d => Number(d.value) || 0);
    let min = opts.min !== undefined ? opts.min : Math.min(...values);
    let max = opts.max !== undefined ? opts.max : Math.max(...values);
    if (max - min < 1) { max = min + 2; }
    const stepX = data.length > 1 ? innerW / (data.length - 1) : innerW;

    let grid = '';
    for (let i = 0; i <= 3; i++) {
        const y = padT + innerH * i / 3;
        const val = max - (max - min) * i / 3;
        const label = Math.abs(val - Math.round(val)) < 0.05 ? Math.round(val) : val.toFixed(1);
        grid += `<line x1="${padL}" y1="${y}" x2="${w - padR}" y2="${y}" stroke="#eef2f8"/>`;
        grid += `<text x="${padL - 8}" y="${y + 3.5}" font-size="9" fill="#9aa8c0" text-anchor="end">${label}%</text>`;
    }

    const pts = data.map((d, i) => {
        const x = padL + stepX * i;
        const ratio = Math.max(0, Math.min(1, ((Number(d.value) || 0) - min) / (max - min)));
        const y = padT + innerH - innerH * ratio;
        return { x, y, v: Number(d.value) || 0, date: d.date };
    });

    const line = pts.map((p, i) => `${i === 0 ? 'M' : 'L'}${p.x},${p.y}`).join(' ');
    const area = `${line} L${pts[pts.length - 1].x},${padT + innerH} L${pts[0].x},${padT + innerH} Z`;
    const dots = pts.map(p =>
        `<circle cx="${p.x}" cy="${p.y}" r="3.2" fill="#fff" stroke="#0891b2" stroke-width="2"/>
         <text x="${p.x}" y="${p.y - 9}" font-size="9" fill="#0e7490" text-anchor="middle">${fmtNum(p.v)}</text>`
    ).join('');
    const labels = pts.map(p =>
        `<text x="${p.x}" y="${h - 9}" font-size="9.5" fill="#8b98b0" text-anchor="middle">${esc(p.date)}</text>`
    ).join('');

    return `<div class="chart"><svg viewBox="0 0 ${w} ${h}">
        <defs><linearGradient id="lineFill" x1="0" y1="0" x2="0" y2="1">
            <stop offset="0%" stop-color="#22d3ee" stop-opacity=".28"/>
            <stop offset="100%" stop-color="#22d3ee" stop-opacity="0"/>
        </linearGradient></defs>
        ${grid}
        <path d="${area}" fill="url(#lineFill)"/>
        <path d="${line}" fill="none" stroke="#0891b2" stroke-width="2.2" stroke-linejoin="round" stroke-linecap="round"/>
        ${dots}${labels}
    </svg></div>`;
}

function donutChart(data, colors) {
    const list = (data || []).filter(d => Number(d.value) > 0);
    const total = list.reduce((s, d) => s + Number(d.value), 0);
    if (!total) return chartEmpty();
    const palette = colors || ['#22d3ee', '#38bdf8', '#f59e0b', '#10b981', '#a78bfa', '#94a3b8'];
    const r = 62, cx = 86, cy = 86, sw = 20;
    const C = 2 * Math.PI * r;
    let offset = 0;
    const segs = list.map((d, i) => {
        const len = C * Number(d.value) / total;
        const seg = `<circle cx="${cx}" cy="${cy}" r="${r}" fill="none"
            stroke="${palette[i % palette.length]}" stroke-width="${sw}"
            stroke-dasharray="${len - 2} ${C - len + 2}"
            stroke-dashoffset="${-offset}" transform="rotate(-90 ${cx} ${cy})" stroke-linecap="butt"/>`;
        offset += len;
        return seg;
    }).join('');

    const legend = list.map((d, i) => `
        <div class="chart-legend" style="margin:0 0 6px">
            <span><i style="background:${palette[i % palette.length]}"></i>${esc(d.name)}</span>
            <b style="margin-left:auto;color:#131c31">${fmtInt(d.value)}</b>
        </div>`).join('');

    return `<div style="display:flex;align-items:center;gap:18px;flex-wrap:wrap">
        <div style="flex:0 0 172px">
            <svg viewBox="0 0 172 172" style="width:172px;height:172px">
                ${segs}
                <text x="${cx}" y="${cy - 2}" text-anchor="middle" font-size="22" font-weight="700" fill="#131c31">${fmtInt(total)}</text>
                <text x="${cx}" y="${cy + 18}" text-anchor="middle" font-size="10.5" fill="#8b98b0">合计</text>
            </svg>
        </div>
        <div style="flex:1;min-width:130px;font-size:11.5px;color:#7c8aa5">${legend}</div>
    </div>`;
}

function hbars(data, color = '#0ea5e9') {
    if (!data || !data.length) return chartEmpty();
    const max = Math.max(...data.map(d => Number(d.value) || 0), 1);
    return data.map(d => {
        const pct = Math.max(2, Math.round(Number(d.value) / max * 100));
        return `<div style="margin-bottom:12px">
            <div style="display:flex;justify-content:space-between;font-size:12px;color:#3d4a63;margin-bottom:6px">
                <span>${esc(d.name)}</span><b style="color:#131c31">${fmtInt(d.value)}</b>
            </div>
            <div class="progress-line"><i style="width:${pct}%;background:${color}"></i></div>
        </div>`;
    }).join('');
}

/* ================= 登录 ================= */
function showLogin() {
    $('#app').classList.add('hidden');
    $('#login-layer').classList.remove('hidden');
}

function showApp() {
    $('#login-layer').classList.add('hidden');
    $('#app').classList.remove('hidden');
    const u = state.user || {};
    $('#user-name').textContent = u.realName || u.username || '—';
    $('#user-role').textContent = (u.role || '') + (u.dept ? ' · ' + u.dept : '');
    $('#user-avatar').textContent = (u.realName || u.username || 'U').slice(0, 1);
    const userNav = $('#nav-users');
    if (userNav) {
        userNav.style.display = u.role === '管理员' ? '' : 'none';
    }
    if (u.role !== '管理员' && location.hash === '#/users') {
        location.hash = '#/dashboard';
    }
}

async function doLogin(username, password) {
    const data = await api('/api/auth/login', { method: 'POST', body: { username, password } });
    state.user = data;
    showApp();
    navigate(state.route);
}

$('#login-form').addEventListener('submit', async e => {
    e.preventDefault();
    const err = $('#login-error');
    err.textContent = '';
    const btn = e.target.querySelector('button[type=submit]');
    btn.disabled = true;
    try {
        await doLogin($('#login-username').value.trim(), $('#login-password').value);
    } catch (ex) {
        err.textContent = ex.message;
    } finally {
        btn.disabled = false;
    }
});

$$('.quick-login button').forEach(btn => btn.addEventListener('click', async () => {
    const u = btn.dataset.user, p = btn.dataset.pwd;
    $('#login-username').value = u;
    $('#login-password').value = p;
    try {
        await doLogin(u, p);
        toast('已登录：' + u, 'ok');
    } catch (ex) {
        $('#login-error').textContent = ex.message;
    }
}));

$('#logout-btn').addEventListener('click', async () => {
    try { await api('/api/auth/logout', { method: 'POST' }); } catch (e) { /* ignore */ }
    state.user = null;
    showLogin();
});

/* ================= 路由 ================= */
const views = {};

function navigate(route) {
    if (!views[route]) route = 'dashboard';
    state.route = route;
    const meta = ROUTES[route] || ROUTES.dashboard;
    $('#page-title').textContent = meta.title;
    $('#page-sub').textContent = meta.sub;
    $$('#nav .nav-item').forEach(a => {
        a.classList.toggle('active', a.getAttribute('href') === '#/' + route);
    });
    // 每次导航替换视图容器，避免事件监听重复绑定
    const old = document.getElementById('view');
    const view = old.cloneNode(false);
    old.replaceWith(view);
    view.innerHTML = `<div class="empty">加载中…</div>`;
    Promise.resolve(views[route](view)).catch(err => {
        view.innerHTML = `<div class="card"><div class="empty-box"><div class="big">加载失败</div><div class="hint">${esc(err.message)}</div></div></div>`;
    });
}

window.addEventListener('hashchange', () => {
    const route = (location.hash || '#/dashboard').replace('#/', '');
    if (!state.user) { showLogin(); return; }
    navigate(route);
});

/* ================= 看板 ================= */
views.dashboard = async function (root) {
    const data = await api('/api/dashboard/overview');
    const k = data.kpi;
    const kpiCards = [
        {
            label: '本月产量', value: fmtInt(k.monthOutput), unit: '只',
            foot: `今日投产 ${fmtInt(k.todayOutput)} 只 · 累计追溯 ${fmtInt(k.totalCells)} 只`,
            pct: null,
            icon: '<path d="M3 13h4l2 5 4-12 2 7h6v2h-7l-2-6-3 11H3z"/>'
        },
        {
            label: '一次交验合格率', value: fmtNum(k.fqcPassRate), unit: '%',
            foot: '报告目标 ≥ 98%，客户端不良 ≤ 50 ppm',
            pct: Math.min(100, k.fqcPassRate),
            icon: '<path d="M12 2 4 5v6c0 5 3.4 9.3 8 11 4.6-1.7 8-6 8-11V5l-8-3z"/>'
        },
        {
            label: '设备综合效率 OEE', value: fmtNum(k.oee), unit: '%',
            foot: `运行中 ${k.equipmentRunning} / ${k.equipmentTotal} 台（目标 ≥ 85%）`,
            pct: Math.min(100, k.oee),
            icon: '<path d="M12 8a4 4 0 1 0 0 8 4 4 0 0 0 0-8zm9 4a9 9 0 0 1-.3 2.2l2 1.6-2 3.4-2.4-1a9 9 0 0 1-1.9 1.1L16 23h-4l-.4-2.7a9 9 0 0 1-1.9-1.1l-2.4 1-2-3.4 2-1.6A9 9 0 0 1 7 12c0-.8.3-1.5.3-2.2l-2-1.6 2-3.4 2.4 1A9 9 0 0 1 11.6 1L12 3.7h4l.4 2.7c.7.3 1.3.7 1.9 1.1l2.4-1 2 3.4-2 1.6c.2.7.3 1.4.3 2.2z"/>'
        },
        {
            label: '订单准时交付率', value: fmtNum(k.onTimeRate), unit: '%',
            foot: `在制工单 ${k.activeOrders} 个 · 库存预警 ${k.lowStockCount} 项`,
            pct: Math.min(100, k.onTimeRate),
            icon: '<path d="M20 8h-3V4H3v13h2a3 3 0 0 0 6 0h2a3 3 0 0 0 6 0h2v-5l-3-4zM6 18.5A1.5 1.5 0 1 1 7.5 17 1.5 1.5 0 0 1 6 18.5zm12 0A1.5 1.5 0 1 1 19.5 17 1.5 1.5 0 0 1 18 18.5zM17 12V9.5h2.5l1.8 2.5H17z"/>'
        }
    ];

    root.innerHTML = `
        <div class="grid grid-4">
            ${kpiCards.map(c => `
                <div class="card kpi">
                    <div class="kpi-label">
                        <span class="kpi-icon"><svg viewBox="0 0 24 24">${c.icon}</svg></span>${c.label}
                    </div>
                    <div class="kpi-value">${c.value}<span>${c.unit}</span></div>
                    ${c.pct === null ? '' : `<div class="progress-line" style="margin-top:12px"><i style="width:${c.pct}%"></i></div>`}
                    <div class="kpi-foot">${c.foot}</div>
                </div>`).join('')}
        </div>

        <div class="grid grid-2-1" style="margin-top:16px">
            <div class="card">
                <div class="card-head">
                    <div class="card-title">近 7 日电芯投产趋势<small>按追溯建档数量统计</small></div>
                    <span class="tag tag-cyan">单位：只</span>
                </div>
                <div class="card-body">${barChart(data.outputTrend)}</div>
            </div>
            <div class="card">
                <div class="card-head"><div class="card-title">工单状态分布</div></div>
                <div class="card-body">${donutChart(data.orderStatus)}</div>
            </div>
        </div>

        <div class="grid grid-2" style="margin-top:16px">
            <div class="card">
                <div class="card-head">
                    <div class="card-title">一次交验合格率趋势<small>FQC 成品检验</small></div>
                    <span class="tag tag-green">目标 ≥ 98%</span>
                </div>
                <div class="card-body">${lineChart(data.qualityTrend, { min: 96, max: 100 })}</div>
            </div>
            <div class="card">
                <div class="card-head"><div class="card-title">各产线累计产量</div></div>
                <div class="card-body">${hbars(data.lineOutput)}</div>
                <div class="card-head" style="padding-top:4px"><div class="card-title">设备状态</div></div>
                <div class="card-body">${hbars(data.equipmentStatus, '#22c55e')}</div>
            </div>
        </div>

        <div class="grid grid-2" style="margin-top:16px">
            <div class="card">
                <div class="card-head">
                    <div class="card-title">库存预警</div>
                    <span class="tag ${data.lowStock.length ? 'tag-red' : 'tag-green'}">${data.lowStock.length} 项低于安全库存</span>
                </div>
                <div class="card-body" style="padding-top:0">
                    ${data.lowStock.length ? `<div class="table-wrap"><table class="data">
                        <thead><tr><th>物料名称</th><th>当前库存</th><th>安全库存</th><th>状态</th></tr></thead>
                        <tbody>${data.lowStock.map(m => `
                            <tr><td class="strong">${esc(m.name)}</td>
                            <td class="num">${fmtNum(m.stockQty, 2)} ${esc(m.unit)}</td>
                            <td class="num">${fmtNum(m.safetyStock, 2)} ${esc(m.unit)}</td>
                            <td>${tag('需补货', 'tag-red')}</td></tr>`).join('')}
                        </tbody></table></div>` : '<div class="empty">全部物料库存充足</div>'}
                </div>
            </div>
            <div class="card">
                <div class="card-head">
                    <div class="card-title">运营绩效目标对照</div>
                    <small class="hint">依据报告表 6-3</small>
                </div>
                <div class="card-body">
                    ${[
                        ['一次交验合格率', fmtNum(k.fqcPassRate) + '%', '≥ 98%', k.fqcPassRate >= 98],
                        ['设备综合效率 OEE', fmtNum(k.oee) + '%', '≥ 85%', k.oee >= 85],
                        ['订单准时交付率', fmtNum(k.onTimeRate) + '%', '≥ 98%', k.onTimeRate >= 98],
                        ['原材料周转天数', fmtNum(k.avgTurnoverDays) + ' 天', '≤ 45 天', k.avgTurnoverDays > 0 && k.avgTurnoverDays <= 45],
                    ].map(r => `<div class="stat-row">
                        <span class="label">${r[0]}</span>
                        <span class="value">${r[1]} <span class="tag ${r[3] ? 'tag-green' : 'tag-orange'}" style="margin-left:8px">${r[2]}</span></span>
                    </div>`).join('')}
                    <div class="hint" style="margin-top:12px">数据来源：MES 工单报工、QMS 检验记录、设备状态采集网关。</div>
                </div>
            </div>
        </div>`;
};

/* ================= 工单 ================= */
async function loadOrderOptions() {
    if (!state.cache.orderOptions) {
        state.cache.orderOptions = await api('/api/work-orders/options');
    }
    return state.cache.orderOptions;
}

views.orders = async function (root) {
    const opts = await loadOrderOptions();
    const f = state.orderFilter;
    root.innerHTML = `
        <div class="toolbar">
            <div class="toolbar-left">
                <select class="select" id="f-status">
                    <option value="">全部状态</option>
                    ${['待派发', '已派发', '生产中', '已完成', '已关闭'].map(s =>
                        `<option value="${s}" ${f.status === s ? 'selected' : ''}>${s}</option>`).join('')}
                </select>
                <input class="input search" id="f-keyword" placeholder="搜索工单号 / 产品 / 客户" value="${esc(f.keyword)}">
                <button class="btn" id="btn-refresh">查询</button>
            </div>
            <button class="btn btn-primary" id="btn-new-order">＋ 新建工单</button>
        </div>
        <div class="card"><div class="card-body" style="padding:0" id="order-table"></div></div>`;

    const render = async () => {
        const list = await api(`/api/work-orders?status=${encodeURIComponent(f.status)}&keyword=${encodeURIComponent(f.keyword)}`);
        const box = $('#order-table');
        if (!list.length) {
            box.innerHTML = '<div class="empty">暂无工单数据</div>';
            return;
        }
        box.innerHTML = `<div class="table-wrap"><table class="data">
            <thead><tr>
                <th>工单号</th><th>产品型号</th><th>产线</th><th>客户</th>
                <th>计划 / 实际（只）</th><th>不良</th><th>计划完成</th><th>状态</th><th>优先级</th><th style="text-align:right">操作</th>
            </tr></thead>
            <tbody>${list.map(o => `
                <tr>
                    <td class="strong">${esc(o.orderNo)}</td>
                    <td>${esc(o.productName || o.productCode)}</td>
                    <td>${esc(o.lineName)}</td>
                    <td>${esc(o.customer || '-')}</td>
                    <td class="num">${fmtInt(o.planQty)} / <b>${fmtInt(o.actualQty)}</b></td>
                    <td class="num">${fmtInt(o.defectQty)}</td>
                    <td>${esc(o.planEnd || '-')}</td>
                    <td>${orderTag(o.status)}</td>
                    <td>${tag(o.priority, o.priority === '高' ? 'tag-red' : (o.priority === '中' ? 'tag-orange' : 'tag-gray'))}</td>
                    <td style="text-align:right">${orderActions(o)}</td>
                </tr>`).join('')}
            </tbody></table></div>`;
    };

    const orderActions = (o) => {
        const btns = [];
        if (o.status === '待派发') {
            btns.push(`<button class="btn btn-sm" data-act="edit" data-id="${o.id}">编辑</button>`);
            btns.push(`<button class="btn btn-sm btn-primary" data-act="release" data-id="${o.id}">派发</button>`);
            btns.push(`<button class="btn btn-sm btn-danger" data-act="delete" data-id="${o.id}">删除</button>`);
        } else if (o.status === '已派发') {
            btns.push(`<button class="btn btn-sm btn-primary" data-act="start" data-id="${o.id}">开工</button>`);
        } else if (o.status === '生产中') {
            btns.push(`<button class="btn btn-sm" data-act="report" data-id="${o.id}">报工</button>`);
            btns.push(`<button class="btn btn-sm btn-primary" data-act="complete" data-id="${o.id}">完工</button>`);
        } else {
            btns.push(`<span class="hint">已结束</span>`);
        }
        return btns.join(' ');
    };

    await render();

    $('#btn-refresh').addEventListener('click', () => {
        f.status = $('#f-status').value;
        f.keyword = $('#f-keyword').value.trim();
        render().catch(e => toast(e.message, 'err'));
    });

    $('#f-keyword').addEventListener('keydown', e => {
        if (e.key === 'Enter') $('#btn-refresh').click();
    });

    $('#btn-new-order').addEventListener('click', () => {
        const productOptions = opts.products.map(p => ({
            value: p.id, label: `${p.series} · ${p.spec}（${p.capacityMah} mAh / ${p.energyDensity} Wh/L）`
        }));
        const lineOptions = opts.lines.map(l => ({
            value: l.id, label: `${l.name}（年产能 ${l.annualCapacity} 万只）`
        }));
        openFormModal({
            title: '新建生产工单',
            fields: [
                { name: 'productId', label: '产品型号', type: 'select', options: productOptions, required: true, placeholder: '请选择产品型号' },
                { name: 'lineId', label: '生产线', type: 'select', options: lineOptions, required: true, placeholder: '请选择生产线' },
                { name: 'customer', label: '客户', type: 'text', placeholder: '如：常州头部手表品牌A' },
                { name: 'planQty', label: '计划数量（只）', type: 'number', required: true, min: 1, placeholder: '如：20000' },
                { name: 'planStart', label: '计划开始', type: 'date', full: false },
                { name: 'planEnd', label: '计划完成', type: 'date' },
                { name: 'priority', label: '优先级', type: 'select', options: [
                    { value: '高', label: '高' }, { value: '中', label: '中' }, { value: '低', label: '低' }
                ], placeholder: '请选择优先级' },
                { name: 'remark', label: '备注', type: 'textarea', full: true, placeholder: '工艺要求、交付说明等' },
            ],
            values: { priority: '中' },
            submitText: '创建工单',
            onSubmit: async (data) => {
                data.productId = Number(data.productId);
                data.lineId = Number(data.lineId);
                data.createdBy = state.user.username;
                await api('/api/work-orders', { method: 'POST', body: data });
                toast('工单创建成功', 'ok');
                await render();
            }
        });
    });

    $('#order-table').addEventListener('click', async e => {
        const btn = e.target.closest('button[data-act]');
        if (!btn) return;
        const id = Number(btn.dataset.id);
        const act = btn.dataset.act;
        try {
            if (act === 'release') {
                await api(`/api/work-orders/${id}/status?status=${encodeURIComponent('已派发')}`, { method: 'POST' });
                toast('工单已派发', 'ok');
                await render();
            } else if (act === 'start') {
                await api(`/api/work-orders/${id}/status?status=${encodeURIComponent('生产中')}`, { method: 'POST' });
                toast('工单已开工', 'ok');
                await render();
            } else if (act === 'delete') {
                if (!confirm('确认删除该工单？')) return;
                await api(`/api/work-orders/${id}`, { method: 'DELETE' });
                toast('工单已删除', 'ok');
                await render();
            } else if (act === 'report' || act === 'complete') {
                const order = await api(`/api/work-orders/${id}`);
                openFormModal({
                    title: act === 'report' ? '生产报工' : '工单完工确认',
                    fields: [
                        { name: 'actualQty', label: '累计实际产量（只）', type: 'number', required: true, min: 0 },
                        { name: 'defectQty', label: '不良数量（只）', type: 'number', min: 0 },
                        { name: 'remark', label: '说明', type: 'textarea', full: true, placeholder: '本批次异常说明（可选）' },
                    ],
                    values: {
                        actualQty: act === 'complete' ? Math.max(order.planQty - order.defectQty, order.actualQty) : order.actualQty,
                        defectQty: order.defectQty,
                    },
                    submitText: act === 'report' ? '提交报工' : '确认完工',
                    onSubmit: async (data) => {
                        await api(`/api/work-orders/${id}/progress`, { method: 'POST', body: data });
                        if (act === 'complete') {
                            await api(`/api/work-orders/${id}/status?status=${encodeURIComponent('已完成')}`, { method: 'POST' });
                        }
                        toast(act === 'report' ? '报工已提交' : '工单已完工', 'ok');
                        await render();
                    }
                });
            } else if (act === 'edit') {
                const order = await api(`/api/work-orders/${id}`);
                openFormModal({
                    title: '编辑工单 ' + order.orderNo,
                    fields: [
                        { name: 'productId', label: '产品型号', type: 'select', required: true,
                          options: opts.products.map(p => ({ value: p.id, label: `${p.series} · ${p.spec}` })) },
                        { name: 'lineId', label: '生产线', type: 'select', required: true,
                          options: opts.lines.map(l => ({ value: l.id, label: l.name })) },
                        { name: 'customer', label: '客户', type: 'text' },
                        { name: 'planQty', label: '计划数量（只）', type: 'number', required: true, min: 1 },
                        { name: 'planStart', label: '计划开始', type: 'date' },
                        { name: 'planEnd', label: '计划完成', type: 'date' },
                        { name: 'priority', label: '优先级', type: 'select', options: [
                            { value: '高', label: '高' }, { value: '中', label: '中' }, { value: '低', label: '低' }] },
                        { name: 'remark', label: '备注', type: 'textarea', full: true },
                    ],
                    values: order,
                    onSubmit: async (data) => {
                        data.productId = Number(data.productId);
                        data.lineId = Number(data.lineId);
                        await api(`/api/work-orders/${id}`, { method: 'PUT', body: data });
                        toast('工单已更新', 'ok');
                        await render();
                    }
                });
            }
        } catch (err) {
            toast(err.message, 'err');
        }
    });
};

/* ================= 电芯追溯 ================= */
views.trace = async function (root) {
    const [recent, orders] = await Promise.all([api('/api/cells'), api('/api/work-orders')]);
    const activeOrders = orders.filter(o => ['已派发', '生产中'].includes(o.status));
    root.innerHTML = `
        <div class="grid grid-2-1">
            <div>
                <div class="card">
                    <div class="card-head">
                        <div class="card-title">电芯追溯查询<small>输入电芯唯一编码</small></div>
                        <span class="tag tag-cyan">一电芯一码</span>
                    </div>
                    <div class="card-body">
                        <div style="display:flex;gap:10px">
                            <input class="input" id="trace-input" placeholder="例如：RL-WP-20260101-0001"
                                   value="${esc(recent.length ? recent[0].cellCode : '')}">
                            <button class="btn btn-primary" id="trace-btn">追溯</button>
                        </div>
                        <div class="hint" style="margin-top:10px">
                            最近建档电芯：${recent.slice(0, 4).map(c =>
                                `<a href="javascript:void(0)" class="trace-chip" data-code="${esc(c.cellCode)}"
                                    style="color:#0e7490;text-decoration:underline;margin-right:10px">${esc(c.cellCode)}</a>`).join('') || '暂无'}
                        </div>
                    </div>
                </div>
                <div id="trace-result" style="margin-top:16px">
                    <div class="card"><div class="empty-box">
                        <div class="big">请输入电芯编码进行追溯</div>
                        <div class="hint">系统将展示该电芯的工单信息、电性能参数及十道关键工序的完整履历。</div>
                    </div></div>
                </div>
            </div>

            <div>
                <div class="card">
                    <div class="card-head"><div class="card-title">批次投产</div></div>
                    <div class="card-body">
                        <div class="form-item">
                            <label class="req">生产工单</label>
                            <select class="select" id="batch-order">
                                ${activeOrders.map(o =>
                                    `<option value="${o.id}">${esc(o.orderNo)} · ${esc(o.productCode)}（计划 ${fmtInt(o.planQty)}）</option>`).join('')
                                    || '<option value="">当前没有已派发/生产中的工单</option>'}
                            </select>
                        </div>
                        <div class="form-item" style="margin-top:12px">
                            <label class="req">投产数量（只）</label>
                            <input class="input" id="batch-count" type="number" value="20" min="1" max="500">
                        </div>
                        <div class="form-item" style="margin-top:12px">
                            <label>操作人</label>
                            <input class="input" id="batch-operator" value="${esc(state.user.realName || state.user.username)}">
                        </div>
                        <button class="btn btn-primary btn-block" id="batch-btn" style="margin-top:16px">生成电芯追溯档案</button>
                        <div class="hint" style="margin-top:10px">投产将按产品编码自动生成唯一电芯码，并写入搅拌至检测十道工序的工艺参数。</div>
                    </div>
                </div>

                <div class="card" style="margin-top:16px">
                    <div class="card-head"><div class="card-title">最近建档</div></div>
                    <div class="card-body" style="padding-top:0">
                        <div class="table-wrap"><table class="data">
                            <thead><tr><th>电芯编码</th><th>状态</th></tr></thead>
                            <tbody>${recent.slice(0, 8).map(c => `
                                <tr><td><a href="javascript:void(0)" class="trace-chip strong"
                                    data-code="${esc(c.cellCode)}" style="color:#0e7490">${esc(c.cellCode)}</a></td>
                                <td>${tag(c.status, c.status === '合格' ? 'tag-green' : 'tag-red')}</td></tr>`).join('')}
                            </tbody></table></div>
                    </div>
                </div>
            </div>
        </div>`;

    const renderTrace = async (code) => {
        const box = $('#trace-result');
        if (!code) { toast('请输入电芯编码', 'err'); return; }
        box.innerHTML = '<div class="card"><div class="empty">查询中…</div></div>';
        try {
            const data = await api('/api/cells/' + encodeURIComponent(code));
            const c = data.cell;
            box.innerHTML = `
                <div class="trace-head">
                    <div>
                        <div class="trace-code">${esc(c.cellCode)}</div>
                        <div class="trace-sub">工单 ${esc(c.orderNo)} · 产品 ${esc(c.productCode)} ·
                            ${c.status === '合格' ? '检验合格' : '检验不合格'}</div>
                    </div>
                    <div class="trace-metrics">
                        <div>容量 mAh<b>${fmtNum(c.capacityMah, 1)}</b></div>
                        <div>电压 V<b>${fmtNum(c.voltage, 3)}</b></div>
                        <div>内阻 mΩ<b>${fmtNum(c.internalResistance, 2)}</b></div>
                        <div>建档时间<b>${esc((c.createdAt || '').slice(0, 10))}</b></div>
                    </div>
                </div>
                <div class="card">
                    <div class="card-head">
                        <div class="card-title">工序履历<small>共 ${data.processes.length} 道工序</small></div>
                        <span class="tag ${c.status === '合格' ? 'tag-green' : 'tag-red'}">${esc(c.status)}</span>
                    </div>
                    <div class="card-body">
                        <div class="timeline">
                            ${data.processes.map(p => `
                                <div class="tl-item ${p.result === '不合格' ? 'bad' : ''}">
                                    <div class="tl-head">
                                        <span>${esc(p.seqNo)}. ${esc(p.processName)}</span>
                                        ${resultTag(p.result)}
                                    </div>
                                    <div class="tl-meta">
                                        设备 ${esc(p.equipmentCode)} · 操作人 ${esc(p.operator)} · ${esc(p.occurredAt || '')}
                                    </div>
                                    <div class="tl-param">${esc(p.paramValue || '')}</div>
                                </div>`).join('')}
                        </div>
                    </div>
                </div>`;
        } catch (err) {
            box.innerHTML = `<div class="card"><div class="empty-box"><div class="big">未找到该电芯</div>
                <div class="hint">${esc(err.message)}</div></div></div>`;
        }
    };

    $('#trace-btn').addEventListener('click', () => renderTrace($('#trace-input').value.trim()));
    $('#trace-input').addEventListener('keydown', e => {
        if (e.key === 'Enter') renderTrace($('#trace-input').value.trim());
    });

    root.addEventListener('click', e => {
        const chip = e.target.closest('.trace-chip');
        if (chip && root.contains(chip)) {
            const code = chip.dataset.code;
            $('#trace-input').value = code;
            renderTrace(code);
            return;
        }
        if (e.target.id === 'batch-btn') {
            const orderId = Number($('#batch-order').value);
            const count = Number($('#batch-count').value);
            if (!orderId) { toast('请选择生产工单', 'err'); return; }
            api('/api/cells/batch', {
                method: 'POST',
                body: { workOrderId: orderId, count, operator: $('#batch-operator').value }
            }).then(res => {
                toast(`已生成 ${res.count} 只电芯（${res.firstCode} ~ ${res.lastCode}）`, 'ok');
                navigate('trace');
            }).catch(err => toast(err.message, 'err'));
        }
    });

    if (recent.length) {
        renderTrace(recent[0].cellCode);
    }
};

/* ================= 设备 ================= */
views.equipment = async function (root) {
    const summary = await api('/api/equipments/summary');
    const f = state.equipFilter;
    root.innerHTML = `
        <div class="grid grid-4">
            <div class="card kpi"><div class="kpi-label">设备总数</div>
                <div class="kpi-value">${summary.total}<span>台</span></div>
                <div class="kpi-foot">报告附表 4：86 台（套）关键工艺设备</div></div>
            <div class="card kpi"><div class="kpi-label">运行中</div>
                <div class="kpi-value">${summary.statusCount['运行'] || 0}<span>台</span></div>
                <div class="kpi-foot">待机 ${summary.statusCount['待机'] || 0} 台 · 保养 ${summary.statusCount['保养'] || 0} 台</div></div>
            <div class="card kpi"><div class="kpi-label">平均 OEE</div>
                <div class="kpi-value">${fmtNum(summary.avgOee)}<span>%</span></div>
                <div class="progress-line" style="margin-top:12px"><i style="width:${Math.min(100, summary.avgOee)}%"></i></div>
                <div class="kpi-foot">目标 ≥ 85%</div></div>
            <div class="card kpi"><div class="kpi-label">故障设备</div>
                <div class="kpi-value">${summary.statusCount['故障'] || 0}<span>台</span></div>
                <div class="kpi-foot">需立即安排检修</div></div>
        </div>

        <div class="toolbar" style="margin-top:16px">
            <div class="toolbar-left">
                <select class="select" id="eq-category">
                    <option value="">全部工序</option>
                    ${['前段', '中段', '后段', '检测', '公用'].map(c =>
                        `<option value="${c}" ${f.category === c ? 'selected' : ''}>${c}设备</option>`).join('')}
                </select>
                <select class="select" id="eq-status">
                    <option value="">全部状态</option>
                    ${['运行', '待机', '保养', '故障'].map(s =>
                        `<option value="${s}" ${f.status === s ? 'selected' : ''}>${s}</option>`).join('')}
                </select>
                <input class="input search" id="eq-keyword" placeholder="搜索设备名称 / 编号" value="${esc(f.keyword)}">
                <button class="btn" id="eq-query">查询</button>
            </div>
            <span class="hint">OEE = 时间开动率 × 性能开动率 × 合格品率</span>
        </div>
        <div class="card"><div class="card-body" style="padding:0" id="eq-table"></div></div>`;

    const render = async () => {
        const list = await api(`/api/equipments?category=${encodeURIComponent(f.category)}&status=${encodeURIComponent(f.status)}&keyword=${encodeURIComponent(f.keyword)}`);
        const box = $('#eq-table');
        if (!list.length) { box.innerHTML = '<div class="empty">暂无设备数据</div>'; return; }
        box.innerHTML = `<div class="table-wrap"><table class="data">
            <thead><tr>
                <th>设备编号</th><th>设备名称</th><th>型号 / 能力</th><th>工序</th><th>所属产线</th>
                <th>状态</th><th style="width:170px">OEE</th><th>运行 / 停机 (h)</th><th style="text-align:right">操作</th>
            </tr></thead>
            <tbody>${list.map(e => `
                <tr>
                    <td class="strong">${esc(e.code)}</td>
                    <td>${esc(e.name)}</td>
                    <td><span class="hint">${esc(e.model || '-')}</span></td>
                    <td>${tag(e.category, 'tag-gray')}</td>
                    <td>${esc(e.lineName || '公用')}</td>
                    <td>${equipTag(e.status)}</td>
                    <td>
                        <div style="display:flex;align-items:center;gap:8px">
                            <div class="progress-line" style="flex:1"><i style="width:${Math.min(100, e.oee)}%"></i></div>
                            <span class="num" style="font-size:11.5px;color:#3d4a63">${fmtNum(e.oee)}%</span>
                        </div>
                    </td>
                    <td class="num">${fmtNum(e.runHours, 0)} / ${fmtNum(e.downtimeHours, 0)}</td>
                    <td style="text-align:right">
                        <button class="btn btn-sm" data-act="status" data-id="${e.id}" data-status="${e.status === '运行' ? '待机' : '运行'}"
                            data-name="${esc(e.name)}">${e.status === '运行' ? '停机' : '启动'}</button>
                        <button class="btn btn-sm" data-act="maintain" data-id="${e.id}" data-name="${esc(e.name)}">保养</button>
                    </td>
                </tr>`).join('')}
            </tbody></table></div>`;
    };

    await render();

    $('#eq-query').addEventListener('click', () => {
        f.category = $('#eq-category').value;
        f.status = $('#eq-status').value;
        f.keyword = $('#eq-keyword').value.trim();
        render().catch(e => toast(e.message, 'err'));
    });

    $('#eq-table').addEventListener('click', async e => {
        const btn = e.target.closest('button[data-act]');
        if (!btn) return;
        const id = btn.dataset.id;
        try {
            if (btn.dataset.act === 'status') {
                await api(`/api/equipments/${id}/status?status=${encodeURIComponent(btn.dataset.status)}`, { method: 'POST' });
                toast(`${btn.dataset.name} 已切换为 ${btn.dataset.status}`, 'ok');
            } else {
                await api(`/api/equipments/${id}/maintain`, { method: 'POST' });
                toast(`${btn.dataset.name} 保养完成`, 'ok');
            }
            navigate('equipment');
        } catch (err) {
            toast(err.message, 'err');
        }
    });
};

/* ================= 质量 ================= */
views.quality = async function (root) {
    const summary = await api('/api/quality/summary');
    const f = state.qualityFilter;
    const fqc = summary.FQC || { passRate: 0 }, ipqc = summary.IPQC || { passRate: 0 }, iqc = summary.IQC || { passRate: 0 };
    root.innerHTML = `
        <div class="grid grid-4">
            <div class="card kpi"><div class="kpi-label">综合一次交验合格率</div>
                <div class="kpi-value">${fmtNum(summary.overall)}<span>%</span></div>
                <div class="kpi-foot">目标 ≥ 98%</div></div>
            <div class="card kpi"><div class="kpi-label">FQC 成品检验</div>
                <div class="kpi-value">${fmtNum(fqc.passRate)}<span>%</span></div>
                <div class="kpi-foot">抽检 ${fmtInt(fqc.sampleQty)} 只</div></div>
            <div class="card kpi"><div class="kpi-label">IPQC 过程检验</div>
                <div class="kpi-value">${fmtNum(ipqc.passRate)}<span>%</span></div>
                <div class="kpi-foot">抽检 ${fmtInt(ipqc.sampleQty)} 只</div></div>
            <div class="card kpi"><div class="kpi-label">IQC 来料检验</div>
                <div class="kpi-value">${fmtNum(iqc.passRate)}<span>%</span></div>
                <div class="kpi-foot">抽检 ${fmtInt(iqc.sampleQty)} 只</div></div>
        </div>

        <div class="toolbar" style="margin-top:16px">
            <div class="toolbar-left">
                <select class="select" id="q-type">
                    <option value="">全部类型</option>
                    ${['IQC', 'IPQC', 'FQC'].map(t => `<option value="${t}" ${f.type === t ? 'selected' : ''}>${t}</option>`).join('')}
                </select>
                <input class="input search" id="q-keyword" placeholder="搜索检验单号 / 工单号 / 工序" value="${esc(f.keyword)}">
                <button class="btn" id="q-query">查询</button>
            </div>
            <button class="btn btn-primary" id="q-new">＋ 新增检验记录</button>
        </div>
        <div class="card"><div class="card-body" style="padding:0" id="q-table"></div></div>`;

    const render = async () => {
        const list = await api(`/api/quality?type=${encodeURIComponent(f.type)}&keyword=${encodeURIComponent(f.keyword)}`);
        const box = $('#q-table');
        if (!list.length) { box.innerHTML = '<div class="empty">暂无检验记录</div>'; return; }
        box.innerHTML = `<div class="table-wrap"><table class="data">
            <thead><tr>
                <th>检验单号</th><th>类型</th><th>工单</th><th>检验工序</th>
                <th>抽检</th><th>合格</th><th>不合格</th><th>合格率</th><th>不良 ppm</th>
                <th>检验员</th><th>检验时间</th><th>结论</th><th></th>
            </tr></thead>
            <tbody>${list.map(q => `
                <tr>
                    <td class="strong">${esc(q.inspectNo)}</td>
                    <td>${typeTag(q.type)}</td>
                    <td>${esc(q.orderNo || '-')}</td>
                    <td>${esc(q.processName || '-')}</td>
                    <td class="num">${fmtInt(q.sampleQty)}</td>
                    <td class="num">${fmtInt(q.passQty)}</td>
                    <td class="num">${fmtInt(q.failQty)}</td>
                    <td class="num"><b>${fmtNum(q.passRate)}%</b></td>
                    <td class="num">${fmtInt(q.ppm)}</td>
                    <td>${esc(q.inspector || '-')}</td>
                    <td>${esc((q.inspectedAt || '').slice(0, 16))}</td>
                    <td>${resultTag(q.result)}</td>
                    <td style="text-align:right"><button class="btn btn-sm btn-danger" data-del="${q.id}">删除</button></td>
                </tr>`).join('')}
            </tbody></table></div>`;
    };

    await render();

    const orders = await api('/api/work-orders');
    $('#q-query').addEventListener('click', () => {
        f.type = $('#q-type').value;
        f.keyword = $('#q-keyword').value.trim();
        render().catch(e => toast(e.message, 'err'));
    });

    $('#q-new').addEventListener('click', () => {
        openFormModal({
            title: '新增检验记录',
            fields: [
                { name: 'type', label: '检验类型', type: 'select', required: true,
                  options: [{ value: 'IQC', label: 'IQC 来料检验' }, { value: 'IPQC', label: 'IPQC 过程检验' }, { value: 'FQC', label: 'FQC 成品检验' }] },
                { name: 'orderNo', label: '关联工单', type: 'select', placeholder: '可不选',
                  options: orders.map(o => ({ value: o.orderNo, label: `${o.orderNo} · ${o.productCode}` })) },
                { name: 'processName', label: '检验工序', type: 'text', required: true, placeholder: '如：涂布工序' },
                { name: 'sampleQty', label: '抽检数量', type: 'number', required: true, min: 1 },
                { name: 'passQty', label: '合格数量', type: 'number', required: true, min: 0 },
                { name: 'inspector', label: '检验员', type: 'text' },
                { name: 'defectDesc', label: '不良描述', type: 'text', full: true, placeholder: '如：极片边缘毛刺' },
                { name: 'remark', label: '备注', type: 'textarea', full: true },
            ],
            values: { type: 'FQC', inspector: state.user.realName || state.user.username },
            submitText: '提交检验',
            onSubmit: async (data) => {
                data.sampleQty = Number(data.sampleQty);
                data.passQty = Number(data.passQty);
                const order = orders.find(o => o.orderNo === data.orderNo);
                data.workOrderId = order ? order.id : null;
                await api('/api/quality', { method: 'POST', body: data });
                toast('检验记录已保存', 'ok');
                navigate('quality');
            }
        });
    });

    $('#q-table').addEventListener('click', async e => {
        const btn = e.target.closest('button[data-del]');
        if (!btn) return;
        if (!confirm('确认删除该检验记录？')) return;
        try {
            await api('/api/quality/' + btn.dataset.del, { method: 'DELETE' });
            toast('已删除', 'ok');
            navigate('quality');
        } catch (err) {
            toast(err.message, 'err');
        }
    });
};

/* ================= 物料库存 ================= */
views.materials = async function (root) {
    const [list, movements] = await Promise.all([
        api('/api/materials'),
        api('/api/materials/movements')
    ]);
    const low = list.filter(m => m.lowStock).length;
    root.innerHTML = `
        <div class="toolbar">
            <div class="toolbar-left">
                <span class="tag ${low ? 'tag-red' : 'tag-green'}">${low} 项低于安全库存</span>
                <span class="hint">周转天数 = 当前库存 ÷ 日均耗用量（目标 ≤ 45 天）</span>
            </div>
        </div>
        <div class="card">
            <div class="card-head"><div class="card-title">关键材料库存</div></div>
            <div class="card-body" style="padding:0">
                <div class="table-wrap"><table class="data">
                    <thead><tr>
                        <th>物料编码</th><th>物料名称</th><th>类别</th><th>当前库存</th><th>安全库存</th>
                        <th>周转天数</th><th>单价（元）</th><th>供应商</th><th>状态</th><th style="text-align:right">操作</th>
                    </tr></thead>
                    <tbody>${list.map(m => `
                        <tr>
                            <td class="strong">${esc(m.code)}</td>
                            <td>${esc(m.name)}</td>
                            <td>${tag(m.category, 'tag-gray')}</td>
                            <td class="num"><b>${fmtNum(m.stockQty, 2)}</b> ${esc(m.unit)}</td>
                            <td class="num">${fmtNum(m.safetyStock, 2)} ${esc(m.unit)}</td>
                            <td class="num">${fmtNum(m.turnoverDays)} 天</td>
                            <td class="num">${fmtNum(m.unitPrice, 2)}</td>
                            <td>${esc(m.supplier || '-')}</td>
                            <td>${m.lowStock ? tag('库存不足', 'tag-red') : tag('充足', 'tag-green')}</td>
                            <td style="text-align:right">
                                <button class="btn btn-sm" data-stock="${m.id}" data-name="${esc(m.name)}" data-unit="${esc(m.unit)}">出入库</button>
                            </td>
                        </tr>`).join('')}
                    </tbody></table></div>
            </div>
        </div>

        <div class="card" style="margin-top:16px">
            <div class="card-head"><div class="card-title">最近出入库流水</div></div>
            <div class="card-body" style="padding:0">
                <div class="table-wrap"><table class="data">
                    <thead><tr><th>时间</th><th>物料</th><th>类型</th><th>数量</th><th>操作人</th><th>备注</th></tr></thead>
                    <tbody>${movements.map(m => `
                        <tr>
                            <td>${esc((m.createdAt || '').slice(0, 16))}</td>
                            <td>${esc(m.materialName)}</td>
                            <td>${tag(m.type, m.type === '入库' ? 'tag-green' : 'tag-orange')}</td>
                            <td class="num">${fmtNum(m.qty, 2)}</td>
                            <td>${esc(m.operator || '-')}</td>
                            <td><span class="hint">${esc(m.remark || '-')}</span></td>
                        </tr>`).join('') || '<tr><td colspan="6"><div class="empty">暂无流水</div></td></tr>'}
                    </tbody></table></div>
            </div>
        </div>`;

    root.addEventListener('click', e => {
        const btn = e.target.closest('button[data-stock]');
        if (!btn) return;
        openFormModal({
            title: '物料出入库 · ' + btn.dataset.name,
            fields: [
                { name: 'type', label: '类型', type: 'select', required: true,
                  options: [{ value: '入库', label: '入库' }, { value: '出库', label: '出库' }] },
                { name: 'qty', label: `数量（${btn.dataset.unit}）`, type: 'number', required: true, min: 0.01, step: '0.01' },
                { name: 'operator', label: '操作人', type: 'text' },
                { name: 'remark', label: '备注', type: 'textarea', full: true, placeholder: '如：供应商送货入库 / 生产领料' },
            ],
            values: { type: '入库', operator: state.user.realName || state.user.username },
            submitText: '确认提交',
            onSubmit: async (data) => {
                await api('/api/materials/stock', {
                    method: 'POST',
                    body: {
                        materialId: Number(btn.dataset.stock),
                        type: data.type,
                        qty: Number(data.qty),
                        operator: data.operator,
                        remark: data.remark
                    }
                });
                toast('出入库成功', 'ok');
                navigate('materials');
            }
        });
    });
};

/* ================= 产品型号 ================= */
views.products = async function (root) {
    const list = await api('/api/base/products');
    root.innerHTML = `
        <div class="toolbar">
            <div class="toolbar-left"><span class="hint">产品矩阵依据报告表 3-4，覆盖手表、耳机、AR 眼镜、戒指与医疗贴片。</span></div>
            <button class="btn btn-primary" id="p-new">＋ 新增产品</button>
        </div>
        <div class="card"><div class="card-body" style="padding:0">
            <div class="table-wrap"><table class="data">
                <thead><tr>
                    <th>产品编码</th><th>产品系列</th><th>型号</th><th>典型规格</th>
                    <th>容量 (mAh)</th><th>能量密度 (Wh/L)</th><th>主要应用</th><th>状态</th><th style="text-align:right">操作</th>
                </tr></thead>
                <tbody>${list.map(p => `
                    <tr>
                        <td class="strong">${esc(p.code)}</td>
                        <td>${esc(p.series)}</td>
                        <td>${esc(p.modelName || '-')}</td>
                        <td>${esc(p.spec)}</td>
                        <td class="num">${fmtInt(p.capacityMah)}</td>
                        <td class="num"><b>${fmtInt(p.energyDensity)}</b></td>
                        <td>${esc(p.application)}</td>
                        <td>${tag(p.status, p.status === '量产' ? 'tag-green' : 'tag-orange')}</td>
                        <td style="text-align:right">
                            <button class="btn btn-sm" data-edit="${p.id}">编辑</button>
                            <button class="btn btn-sm btn-danger" data-del="${p.id}">删除</button>
                        </td>
                    </tr>`).join('')}
                </tbody></table></div>
        </div></div>`;

    const open = (product) => {
        openFormModal({
            title: product ? '编辑产品 ' + product.code : '新增产品型号',
            fields: [
                { name: 'code', label: '产品编码', type: 'text', required: true, placeholder: '如：RL-W' },
                { name: 'series', label: '产品系列', type: 'text', required: true, placeholder: '如：RL-W 系列' },
                { name: 'modelName', label: '型号', type: 'text', placeholder: '如：RL-W' },
                { name: 'spec', label: '典型规格', type: 'text', placeholder: '如：30×20×2.0 mm' },
                { name: 'capacityMah', label: '容量 (mAh)', type: 'number', min: 1 },
                { name: 'energyDensity', label: '能量密度 (Wh/L)', type: 'number', min: 1 },
                { name: 'application', label: '主要应用', type: 'text', full: true },
                { name: 'status', label: '状态', type: 'select', options: [
                    { value: '量产', label: '量产' }, { value: '中试', label: '中试' }, { value: '停用', label: '停用' }] },
            ],
            values: product || { status: '量产' },
            onSubmit: async (data) => {
                data.capacityMah = data.capacityMah === null ? null : Number(data.capacityMah);
                data.energyDensity = data.energyDensity === null ? null : Number(data.energyDensity);
                if (product) data.id = product.id;
                await api('/api/base/products', { method: 'POST', body: data });
                toast('产品已保存', 'ok');
                navigate('products');
            }
        });
    };

    $('#p-new').addEventListener('click', () => open(null));

    root.addEventListener('click', async e => {
        const edit = e.target.closest('button[data-edit]');
        const del = e.target.closest('button[data-del]');
        if (edit) {
            open(list.find(p => String(p.id) === edit.dataset.edit));
        } else if (del) {
            if (!confirm('确认删除该产品？')) return;
            try {
                await api('/api/base/products/' + del.dataset.del, { method: 'DELETE' });
                toast('已删除', 'ok');
                navigate('products');
            } catch (err) {
                toast(err.message, 'err');
            }
        }
    });
};

/* ================= 用户 ================= */
views.users = async function (root) {
    if (state.user.role !== '管理员') {
        root.innerHTML = '<div class="card"><div class="empty-box"><div class="big">无访问权限</div><div class="hint">仅管理员可管理账号。</div></div></div>';
        return;
    }
    const list = await api('/api/users');
    root.innerHTML = `
        <div class="toolbar">
            <div class="toolbar-left"><span class="hint">角色分为管理员 / 生产 / 质量，对应报告 6.2 运营组织方案中的部门分工。</span></div>
            <button class="btn btn-primary" id="u-new">＋ 新增账号</button>
        </div>
        <div class="card"><div class="card-body" style="padding:0">
            <div class="table-wrap"><table class="data">
                <thead><tr><th>用户名</th><th>姓名</th><th>角色</th><th>部门</th><th>联系电话</th><th>状态</th><th style="text-align:right">操作</th></tr></thead>
                <tbody>${list.map(u => `
                    <tr>
                        <td class="strong">${esc(u.username)}</td>
                        <td>${esc(u.realName || '-')}</td>
                        <td>${tag(u.role, u.role === '管理员' ? 'tag-purple' : (u.role === '质量' ? 'tag-cyan' : 'tag-blue'))}</td>
                        <td>${esc(u.dept || '-')}</td>
                        <td>${esc(u.phone || '-')}</td>
                        <td>${u.status === 1 ? tag('启用', 'tag-green') : tag('停用', 'tag-gray')}</td>
                        <td style="text-align:right">
                            <button class="btn btn-sm" data-edit="${u.id}">编辑</button>
                            <button class="btn btn-sm btn-danger" data-del="${u.id}"
                                ${u.username === 'admin' ? 'disabled' : ''}>删除</button>
                        </td>
                    </tr>`).join('')}
                </tbody></table></div>
        </div></div>`;

    const open = (u) => {
        openFormModal({
            title: u ? '编辑系统账号' : '新增系统账号',
            fields: [
                { name: 'username', label: '用户名', type: 'text', required: true, readonly: !!u },
                { name: 'password', label: u ? '重置密码' : '初始密码', type: 'text',
                  placeholder: u ? '留空则不修改' : '默认 123456' },
                { name: 'realName', label: '姓名', type: 'text' },
                { name: 'role', label: '角色', type: 'select', options: [
                    { value: '管理员', label: '管理员' }, { value: '生产', label: '生产' }, { value: '质量', label: '质量' }] },
                { name: 'dept', label: '部门', type: 'text' },
                { name: 'phone', label: '联系电话', type: 'text' },
            ],
            values: u ? {
                username: u.username,
                realName: u.realName,
                role: u.role,
                dept: u.dept,
                phone: u.phone
            } : { role: '生产' },
            onSubmit: async (data) => {
                if (u) data.id = u.id;
                await api('/api/users', { method: 'POST', body: data });
                toast(u ? '账号已更新' : '账号已创建', 'ok');
                navigate('users');
            }
        });
    };

    $('#u-new').addEventListener('click', () => open());

    root.addEventListener('click', async e => {
        const editBtn = e.target.closest('button[data-edit]');
        if (editBtn) {
            const u = list.find(x => String(x.id) === editBtn.dataset.edit);
            if (u) open(u);
            return;
        }
        const btn = e.target.closest('button[data-del]');
        if (!btn || btn.disabled) return;
        if (!confirm('确认删除该账号？')) return;
        try {
            await api('/api/users/' + btn.dataset.del, { method: 'DELETE' });
            toast('已删除', 'ok');
            navigate('users');
        } catch (err) {
            toast(err.message, 'err');
        }
    });
};

/* ================= 启动 ================= */
(async function boot() {
    try {
        const user = await api('/api/auth/current');
        state.user = user;
        showApp();
    } catch (e) {
        showLogin();
        return;
    }
    const route = (location.hash || '#/dashboard').replace('#/', '');
    navigate(route);
})();
