const TOKEN_KEY = 'smart_asset_token';
const USER_KEY = 'smart_asset_user';

let state = {
  token: localStorage.getItem(TOKEN_KEY) || null,
  user: JSON.parse(localStorage.getItem(USER_KEY) || 'null'),
  assets: [],
  claims: [],
  services: [],
  maintenance: [],
  dashboard: null
};

/* ==================== AUTHENTICATION ==================== */
function switchAuthMode(mode) {
  const isLogin = mode === 'login';
  document.getElementById('tab-login').classList.toggle('active', isLogin);
  document.getElementById('tab-register').classList.toggle('active', !isLogin);
  document.getElementById('login-form').classList.toggle('hidden', !isLogin);
  document.getElementById('register-form').classList.toggle('hidden', isLogin);
}

function fillDemoLogin() {
  document.getElementById('login-email').value = 'alex@smartasset.com';
  document.getElementById('login-password').value = 'demo1234';
}

async function handleLogin(e) {
  e.preventDefault();
  const email = document.getElementById('login-email').value.trim();
  const password = document.getElementById('login-password').value;
  try {
    const data = await api('/api/auth/login', {
      method: 'POST',
      body: JSON.stringify({ email, password })
    }, false);
    setSession(data.token, data.user);
    showToast('Signed in successfully');
    await loadAllData();
  } catch (err) {
    showToast(err.message, true);
  }
}

async function handleRegister(e) {
  e.preventDefault();
  const fullName = document.getElementById('reg-name').value.trim();
  const email = document.getElementById('reg-email').value.trim();
  const phone = document.getElementById('reg-phone').value.trim();
  const password = document.getElementById('reg-password').value;
  try {
    const data = await api('/api/auth/register', {
      method: 'POST',
      body: JSON.stringify({ fullName, email, phone, password })
    }, false);
    setSession(data.token, data.user);
    showToast('Account created! Welcome to Smart Asset Manager');
    await loadAllData();
  } catch (err) {
    showToast(err.message, true);
  }
}

function setSession(token, user) {
  state.token = token;
  state.user = user;
  localStorage.setItem(TOKEN_KEY, token);
  localStorage.setItem(USER_KEY, JSON.stringify(user));
  showAppShell();
}

function logout() {
  state.token = null;
  state.user = null;
  localStorage.removeItem(TOKEN_KEY);
  localStorage.removeItem(USER_KEY);
  document.getElementById('app-shell').classList.add('hidden');
  document.getElementById('auth-screen').classList.remove('hidden');
}

function showAppShell() {
  document.getElementById('auth-screen').classList.add('hidden');
  document.getElementById('app-shell').classList.remove('hidden');
  document.getElementById('user-display-name').textContent = state.user ? state.user.fullName : 'User';
}

/* ==================== API CLIENT ==================== */
async function api(url, options = {}, requireAuth = true) {
  const headers = { ...(options.headers || {}) };
  if (!(options.body instanceof FormData)) {
    headers['Content-Type'] = 'application/json';
  }
  if (requireAuth && state.token) {
    headers['Authorization'] = `Bearer ${state.token}`;
  }
  const res = await fetch(url, { ...options, headers });
  if (res.status === 401 && requireAuth) {
    logout();
    throw new Error('Session expired. Please sign in again.');
  }
  if (!res.ok) {
    let msg = 'Request failed';
    try {
      const errData = await res.json();
      msg = errData.message || errData.error || msg;
    } catch (_) {}
    throw new Error(msg);
  }
  return res.json();
}

/* ==================== NAVIGATION ==================== */
function navigate(view) {
  document.querySelectorAll('.view-section').forEach(el => el.classList.add('hidden'));
  document.querySelectorAll('.nav-btn').forEach(btn => btn.classList.remove('active'));
  document.getElementById(`view-${view}`).classList.remove('hidden');
  const activeBtn = document.querySelector(`.nav-btn[data-view="${view}"]`);
  if (activeBtn) activeBtn.classList.add('active');
}

/* ==================== DATA LOADING ==================== */
async function loadAllData() {
  try {
    const [dashboard, assets, claims, services, maintenance] = await Promise.all([
      api('/api/dashboard'),
      api('/api/assets'),
      api('/api/claims'),
      api('/api/services'),
      api('/api/maintenance')
    ]);
    state.dashboard = dashboard;
    state.assets = assets;
    state.claims = claims;
    state.services = services;
    state.maintenance = maintenance;

    populateAssetDropdowns();
    renderDashboard();
    renderAssetsTable();
    renderWarrantiesAndClaims();
    renderServicesTable();
    renderMaintenanceTable();
  } catch (err) {
    showToast(err.message, true);
  }
}

function populateAssetDropdowns() {
  const optionsHtml = state.assets.map(a =>
    `<option value="${a.id}">${escapeHtml(a.name)} (${escapeHtml(a.category)} - ${escapeHtml(a.serialNumber || 'No S/N')})</option>`
  ).join('');

  ['claim-asset-id', 'service-asset-id', 'maint-asset-id'].forEach(id => {
    const el = document.getElementById(id);
    if (el) el.innerHTML = optionsHtml || '<option value="">Register a product first</option>';
  });

  const filterEl = document.getElementById('service-asset-filter');
  if (filterEl) {
    filterEl.innerHTML = '<option value="ALL">Filter by Product: All Assets</option>' + optionsHtml;
  }
}

/* ==================== DASHBOARD & REPORTS ==================== */
function renderDashboard() {
  const d = state.dashboard;
  if (!d) return;

  document.getElementById('kpi-total-assets').textContent = d.totalAssets;
  document.getElementById('kpi-asset-value').textContent = `${Number(d.totalAssetValue).toLocaleString(undefined, { minimumFractionDigits: 2, maximumFractionDigits: 2 })} total purchase value`;
  document.getElementById('kpi-active-warranties').textContent = d.activeWarranties;
  document.getElementById('kpi-expiring-warranties').textContent = `${d.expiringSoonWarranties} expiring soon, ${d.expiredWarranties} expired`;
  document.getElementById('kpi-due-maint').textContent = d.dueMaintenanceCount;
  document.getElementById('kpi-service-spend').textContent = Number(d.totalServiceSpend).toLocaleString(undefined, { minimumFractionDigits: 2, maximumFractionDigits: 2 });
  document.getElementById('kpi-open-claims').textContent = `${d.openClaimsCount} open claims (${d.totalServiceCount} services logged)`;

  // Alerts
  const alertsEl = document.getElementById('dashboard-alerts-list');
  document.getElementById('alerts-count-badge').textContent = `${d.alerts.length} Alerts`;
  if (d.alerts.length === 0) {
    alertsEl.innerHTML = `<p style="font-size:13px;color:var(--muted);">All warranties and maintenance tasks are up to date.</p>`;
  } else {
    alertsEl.innerHTML = d.alerts.map(a => {
      const daysText = a.daysLeft < 0 ? `${Math.abs(a.daysLeft)} days overdue` : a.daysLeft === 0 ? 'Due today' : `In ${a.daysLeft} days`;
      const actionBtn = a.type === 'MAINTENANCE'
        ? `<button class="btn btn-success btn-sm" onclick="quickCompleteMaintenance(${a.scheduleId})">Mark Done</button>`
        : `<button class="btn btn-primary btn-sm" onclick="openClaimModal(${a.assetId})">Claim Assist</button>`;
      return `
        <div class="alert-item ${a.severity.toLowerCase()}">
          <div>
            <div style="font-weight:700;font-size:13px;">${escapeHtml(a.title)}</div>
            <div style="font-size:12px;color:var(--muted);">Due: ${a.dueDate} (${daysText})</div>
          </div>
          ${actionBtn}
        </div>`;
    }).join('');
  }

  // Reports Panel
  const reportsEl = document.getElementById('dashboard-reports-panel');
  const total = Math.max(d.totalAssets, 1);
  const cats = Object.entries(d.categoryCounts || {});
  reportsEl.innerHTML = `
    <div style="margin-bottom:16px;">
      <div class="report-bar-meta"><span>Active Warranty Coverage</span><span>${Math.round((d.activeWarranties / total) * 100)}%</span></div>
      <div class="progress-track"><div class="progress-fill" style="width:${(d.activeWarranties / total) * 100}%;background:var(--success);"></div></div>
    </div>
    <div style="margin-bottom:18px;">
      <div class="report-bar-meta"><span>Expiring Soon (&le;30 days)</span><span>${Math.round((d.expiringSoonWarranties / total) * 100)}%</span></div>
      <div class="progress-track"><div class="progress-fill" style="width:${(d.expiringSoonWarranties / total) * 100}%;background:var(--warning);"></div></div>
    </div>
    <div style="font-size:12px;font-weight:700;color:var(--muted);margin-bottom:8px;text-transform:uppercase;">Assets by Category</div>
    ${cats.length === 0 ? '<p style="font-size:13px;color:var(--muted);">No assets registered.</p>' : cats.map(([cat, count]) => `
      <div class="report-bar-row">
        <div class="report-bar-meta"><span>${escapeHtml(cat)}</span><span>${count} item(s) • Service Spend: ${Number((d.categoryServiceSpend || {})[cat] || 0).toFixed(2)}</span></div>
        <div class="progress-track"><div class="progress-fill" style="width:${(count / total) * 100}%;background:var(--primary);"></div></div>
      </div>
    `).join('')}
  `;

  // Recent Services
  const rsEl = document.getElementById('dash-recent-services');
  rsEl.innerHTML = (d.recentServices || []).length === 0
    ? `<tr><td colspan="4" style="color:var(--muted);text-align:center;">No service records yet</td></tr>`
    : d.recentServices.map(s => `
      <tr>
        <td>${s.serviceDate}</td>
        <td><strong>${escapeHtml(s.assetName || '')}</strong></td>
        <td><span class="badge badge-info">${escapeHtml(s.serviceType)}</span></td>
        <td>${Number(s.cost || 0).toFixed(2)}</td>
      </tr>`).join('');

  // Recent Claims
  const rcEl = document.getElementById('dash-recent-claims');
  rcEl.innerHTML = (d.recentClaims || []).length === 0
    ? `<tr><td colspan="4" style="color:var(--muted);text-align:center;">No warranty claims filed</td></tr>`
    : d.recentClaims.map(c => `
      <tr>
        <td><code>${escapeHtml(c.claimNumber)}</code></td>
        <td><strong>${escapeHtml(c.assetName || '')}</strong></td>
        <td>${claimStatusBadge(c.status)}</td>
        <td>${c.claimDate}</td>
      </tr>`).join('');
}

/* ==================== ASSETS & DOCUMENTS ==================== */
function renderAssetsTable() {
  const q = document.getElementById('asset-search').value.trim().toLowerCase();
  const cat = document.getElementById('asset-category-filter').value;
  const wst = document.getElementById('asset-warranty-filter').value;

  const filtered = state.assets.filter(a => {
    const hay = `${a.name} ${a.brand || ''} ${a.modelNumber || ''} ${a.serialNumber || ''} ${a.vendor || ''}`.toLowerCase();
    if (q && !hay.includes(q)) return false;
    if (cat !== 'ALL' && a.category !== cat) return false;
    if (wst !== 'ALL' && a.warrantyStatus !== wst) return false;
    return true;
  });

  const tbody = document.getElementById('assets-table-body');
  if (filtered.length === 0) {
    tbody.innerHTML = `<tr><td colspan="6" style="text-align:center;color:var(--muted);padding:24px;">No products match your filter.</td></tr>`;
    return;
  }

  tbody.innerHTML = filtered.map(a => `
    <tr>
      <td>
        <strong>${escapeHtml(a.name)}</strong>
        <div style="font-size:12px;color:var(--muted);">${escapeHtml(a.brand || '')} ${escapeHtml(a.modelNumber || '')}</div>
      </td>
      <td><span class="badge badge-muted">${escapeHtml(a.category)}</span></td>
      <td><code>${escapeHtml(a.serialNumber || 'N/A')}</code></td>
      <td>
        <div>${a.purchaseDate}</div>
        <div style="font-size:12px;color:var(--muted);">${Number(a.purchasePrice || 0).toFixed(2)} • ${escapeHtml(a.vendor || '')}</div>
      </td>
      <td style="min-width:170px;">
        ${warrantyBadge(a)}
        <div class="progress-track">
          <div class="progress-fill" style="width:${a.warrantyProgressPercent}%;background:${warrantyColor(a.warrantyStatus)};"></div>
        </div>
      </td>
      <td style="text-align:right;white-space:nowrap;">
        <button class="btn btn-secondary btn-sm" onclick="openDocumentsModal(${a.id})">Bills/Docs</button>
        <button class="btn btn-secondary btn-sm" onclick="openAssetModal(${a.id})">Edit</button>
        <button class="btn btn-danger btn-sm" onclick="deleteAsset(${a.id})">Delete</button>
      </td>
    </tr>
  `).join('');
}

function openAssetModal(assetId = null) {
  const isEdit = assetId !== null;
  document.getElementById('modal-asset-title').textContent = isEdit ? 'Edit Product / Asset' : 'Register New Product / Asset';
  if (isEdit) {
    const a = state.assets.find(x => x.id === assetId);
    if (!a) return;
    document.getElementById('asset-id').value = a.id;
    document.getElementById('asset-name').value = a.name || '';
    document.getElementById('asset-category').value = a.category || 'Electronics';
    document.getElementById('asset-brand').value = a.brand || '';
    document.getElementById('asset-model').value = a.modelNumber || '';
    document.getElementById('asset-serial').value = a.serialNumber || '';
    document.getElementById('asset-vendor').value = a.vendor || '';
    document.getElementById('asset-purchase-date').value = a.purchaseDate || '';
    document.getElementById('asset-price').value = a.purchasePrice ?? 0;
    document.getElementById('asset-warranty-provider').value = a.warrantyProvider || '';
    document.getElementById('asset-warranty-months').value = a.warrantyDurationMonths ?? 12;
    document.getElementById('asset-warranty-terms').value = a.warrantyTerms || '';
    document.getElementById('asset-notes').value = a.notes || '';
  } else {
    document.getElementById('asset-form').reset();
    document.getElementById('asset-id').value = '';
    document.getElementById('asset-purchase-date').value = new Date().toISOString().split('T')[0];
    document.getElementById('asset-warranty-months').value = 12;
  }
  openModal('modal-asset');
}

async function saveAsset(e) {
  e.preventDefault();
  const id = document.getElementById('asset-id').value;
  const payload = {
    name: document.getElementById('asset-name').value.trim(),
    category: document.getElementById('asset-category').value,
    brand: document.getElementById('asset-brand').value.trim(),
    modelNumber: document.getElementById('asset-model').value.trim(),
    serialNumber: document.getElementById('asset-serial').value.trim(),
    vendor: document.getElementById('asset-vendor').value.trim(),
    purchaseDate: document.getElementById('asset-purchase-date').value,
    purchasePrice: parseFloat(document.getElementById('asset-price').value || 0),
    warrantyProvider: document.getElementById('asset-warranty-provider').value.trim(),
    warrantyDurationMonths: parseInt(document.getElementById('asset-warranty-months').value || 12, 10),
    warrantyTerms: document.getElementById('asset-warranty-terms').value.trim(),
    notes: document.getElementById('asset-notes').value.trim()
  };

  try {
    if (id) {
      await api(`/api/assets/${id}`, { method: 'PUT', body: JSON.stringify(payload) });
      showToast('Product updated');
    } else {
      await api('/api/assets', { method: 'POST', body: JSON.stringify(payload) });
      showToast('Product registered');
    }
    closeModal('modal-asset');
    await loadAllData();
  } catch (err) {
    showToast(err.message, true);
  }
}

async function deleteAsset(id) {
  if (!confirm('Delete this product and all its associated records?')) return;
  try {
    await api(`/api/assets/${id}`, { method: 'DELETE' });
    showToast('Product deleted');
    await loadAllData();
  } catch (err) {
    showToast(err.message, true);
  }
}

async function openDocumentsModal(assetId) {
  const a = state.assets.find(x => x.id === assetId);
  if (!a) return;
  document.getElementById('doc-asset-id').value = assetId;
  document.getElementById('doc-modal-title').textContent = `Bills & Warranty Documents — ${a.name}`;
  document.getElementById('doc-asset-summary').innerHTML = `
    <strong>Serial:</strong> ${escapeHtml(a.serialNumber || 'N/A')} &nbsp;|&nbsp;
    <strong>Purchased:</strong> ${a.purchaseDate} from ${escapeHtml(a.vendor || 'Unknown')} &nbsp;|&nbsp;
    <strong>Warranty Expires:</strong> ${a.warrantyExpiryDate}
  `;
  await loadAssetDocuments(assetId);
  openModal('modal-documents');
}

async function loadAssetDocuments(assetId) {
  const docs = await api(`/api/documents?assetId=${assetId}`);
  const tbody = document.getElementById('doc-list-body');
  if (docs.length === 0) {
    tbody.innerHTML = `<tr><td colspan="4" style="text-align:center;color:var(--muted);">No bills or warranty files uploaded yet.</td></tr>`;
    return;
  }
  tbody.innerHTML = docs.map(d => `
    <tr>
      <td><strong>${escapeHtml(d.fileName)}</strong></td>
      <td><span class="badge badge-info">${escapeHtml(d.docType)}</span></td>
      <td>${String(d.uploadedAt).slice(0, 10)}</td>
      <td style="text-align:right;">
        <a class="btn btn-secondary btn-sm" href="/api/documents/${d.id}/download?token=${encodeURIComponent(state.token)}" target="_blank">View / Download</a>
        <button class="btn btn-danger btn-sm" onclick="deleteDocument(${d.id}, ${assetId})">Delete</button>
      </td>
    </tr>
  `).join('');
}

async function uploadDocument(e) {
  e.preventDefault();
  const assetId = document.getElementById('doc-asset-id').value;
  const docType = document.getElementById('doc-type').value;
  const fileInput = document.getElementById('doc-file');
  if (!fileInput.files[0]) return;

  const formData = new FormData();
  formData.append('assetId', assetId);
  formData.append('docType', docType);
  formData.append('file', fileInput.files[0]);

  try {
    await api('/api/documents/upload', { method: 'POST', body: formData });
    fileInput.value = '';
    showToast('Document uploaded');
    await loadAssetDocuments(assetId);
  } catch (err) {
    showToast(err.message, true);
  }
}

async function deleteDocument(docId, assetId) {
  try {
    await api(`/api/documents/${docId}`, { method: 'DELETE' });
    showToast('Document removed');
    await loadAssetDocuments(assetId);
  } catch (err) {
    showToast(err.message, true);
  }
}

/* ==================== WARRANTIES & CLAIM ASSISTANCE ==================== */
function renderWarrantiesAndClaims() {
  const wBody = document.getElementById('warranty-checker-body');
  wBody.innerHTML = state.assets.length === 0
    ? `<tr><td colspan="6" style="text-align:center;color:var(--muted);">No assets registered.</td></tr>`
    : state.assets.map(a => `
      <tr>
        <td><strong>${escapeHtml(a.name)}</strong><div style="font-size:12px;color:var(--muted);">S/N: ${escapeHtml(a.serialNumber || 'N/A')}</div></td>
        <td>${escapeHtml(a.warrantyProvider || 'Manufacturer')}</td>
        <td>${a.warrantyExpiryDate}</td>
        <td>${a.remainingWarrantyDays >= 0 ? `<strong>${a.remainingWarrantyDays} days</strong> left` : `<span style="color:var(--danger);">Expired ${Math.abs(a.remainingWarrantyDays)}d ago</span>`}</td>
        <td>${warrantyBadge(a)}</td>
        <td style="text-align:right;">
          <button class="btn btn-secondary btn-sm" onclick="openDocumentsModal(${a.id})">View Bill</button>
          <button class="btn btn-primary btn-sm" onclick="openClaimModal(${a.id})">Claim Assist</button>
        </td>
      </tr>
    `).join('');

  const cBody = document.getElementById('claims-table-body');
  cBody.innerHTML = state.claims.length === 0
    ? `<tr><td colspan="7" style="text-align:center;color:var(--muted);">No warranty claims recorded yet.</td></tr>`
    : state.claims.map(c => `
      <tr>
        <td><code>${escapeHtml(c.claimNumber)}</code></td>
        <td><strong>${escapeHtml(c.assetName || '')}</strong><div style="font-size:11px;color:var(--muted);">S/N: ${escapeHtml(c.assetSerialNumber || 'N/A')}</div></td>
        <td>${c.claimDate}</td>
        <td>${escapeHtml(c.serviceCenter || '—')}</td>
        <td style="max-width:240px;">${escapeHtml(c.issueDescription)}</td>
        <td>${claimStatusBadge(c.status)}</td>
        <td style="text-align:right;white-space:nowrap;">
          <select class="form-control" style="display:inline-block;width:120px;padding:4px 6px;font-size:12px;" onchange="updateClaimStatus(${c.id}, this.value)">
            ${['SUBMITTED','IN_REVIEW','APPROVED','RESOLVED','REJECTED'].map(s => `<option value="${s}" ${c.status === s ? 'selected' : ''}>${s}</option>`).join('')}
          </select>
          <button class="btn btn-danger btn-sm" onclick="deleteClaim(${c.id})">Del</button>
        </td>
      </tr>
    `).join('');
}

function openClaimModal(preselectedAssetId = null) {
  if (state.assets.length === 0) {
    showToast('Register a product first before filing a claim', true);
    return;
  }
  document.getElementById('claim-date').value = new Date().toISOString().split('T')[0];
  if (preselectedAssetId) {
    document.getElementById('claim-asset-id').value = preselectedAssetId;
  }
  updateClaimAssistBox();
  openModal('modal-claim');
}

async function updateClaimAssistBox() {
  const assetId = Number(document.getElementById('claim-asset-id').value);
  const a = state.assets.find(x => x.id === assetId);
  const box = document.getElementById('claim-assist-preview');
  if (!a) {
    box.innerHTML = '';
    return;
  }
  const docs = await api(`/api/documents?assetId=${assetId}`);
  const docLinks = docs.length === 0
    ? '<span style="color:var(--muted);">No uploaded bills/warranty cards yet.</span>'
    : docs.map(d => `<a href="/api/documents/${d.id}/download?token=${encodeURIComponent(state.token)}" target="_blank" style="color:var(--primary);margin-right:10px;font-weight:600;">${escapeHtml(d.fileName)}</a>`).join('');

  box.innerHTML = `
    <div style="display:flex;justify-content:space-between;align-items:center;">
      <strong>Claim Assistance Summary</strong>
      ${warrantyBadge(a)}
    </div>
    <div class="claim-assist-grid">
      <div><strong>Serial #:</strong> ${escapeHtml(a.serialNumber || 'N/A')}</div>
      <div><strong>Purchase Date:</strong> ${a.purchaseDate}</div>
      <div><strong>Vendor:</strong> ${escapeHtml(a.vendor || 'N/A')}</div>
      <div><strong>Provider:</strong> ${escapeHtml(a.warrantyProvider || 'N/A')}</div>
      <div style="grid-column:1/-1;"><strong>Terms:</strong> ${escapeHtml(a.warrantyTerms || 'Standard terms')}</div>
      <div style="grid-column:1/-1;"><strong>Stored Documents:</strong> ${docLinks}</div>
    </div>
  `;
}

async function saveClaim(e) {
  e.preventDefault();
  const payload = {
    assetId: Number(document.getElementById('claim-asset-id').value),
    claimDate: document.getElementById('claim-date').value,
    serviceCenter: document.getElementById('claim-center').value.trim(),
    issueDescription: document.getElementById('claim-issue').value.trim(),
    estimatedCoverage: parseFloat(document.getElementById('claim-coverage').value || 0),
    status: document.getElementById('claim-status').value
  };
  try {
    await api('/api/claims', { method: 'POST', body: JSON.stringify(payload) });
    closeModal('modal-claim');
    showToast('Warranty claim saved');
    await loadAllData();
  } catch (err) {
    showToast(err.message, true);
  }
}

async function updateClaimStatus(id, status) {
  try {
    await api(`/api/claims/${id}/status`, { method: 'PATCH', body: JSON.stringify({ status }) });
    showToast(`Claim marked ${status}`);
    await loadAllData();
  } catch (err) {
    showToast(err.message, true);
  }
}

async function deleteClaim(id) {
  if (!confirm('Delete this warranty claim record?')) return;
  try {
    await api(`/api/claims/${id}`, { method: 'DELETE' });
    showToast('Claim deleted');
    await loadAllData();
  } catch (err) {
    showToast(err.message, true);
  }
}

/* ==================== SERVICE HISTORY ==================== */
function renderServicesTable() {
  const filterAsset = document.getElementById('service-asset-filter').value;
  const rows = state.services.filter(s => filterAsset === 'ALL' || String(s.assetId) === filterAsset);
  const tbody = document.getElementById('services-table-body');

  tbody.innerHTML = rows.length === 0
    ? `<tr><td colspan="7" style="text-align:center;color:var(--muted);padding:24px;">No service records found.</td></tr>`
    : rows.map(s => `
      <tr>
        <td>${s.serviceDate}</td>
        <td><strong>${escapeHtml(s.assetName || '')}</strong></td>
        <td><span class="badge badge-info">${escapeHtml(s.serviceType)}</span></td>
        <td>${escapeHtml(s.providerName || '—')}</td>
        <td>
          <div>${escapeHtml(s.partsReplaced || '')}</div>
          <div style="font-size:12px;color:var(--muted);">${escapeHtml(s.notes || '')}</div>
        </td>
        <td><strong>${Number(s.cost || 0).toFixed(2)}</strong></td>
        <td style="text-align:right;">
          <button class="btn btn-danger btn-sm" onclick="deleteService(${s.id})">Delete</button>
        </td>
      </tr>
    `).join('');
}

function openServiceModal() {
  if (state.assets.length === 0) {
    showToast('Register a product first before logging service', true);
    return;
  }
  document.getElementById('service-date').value = new Date().toISOString().split('T')[0];
  openModal('modal-service');
}

async function saveServiceRecord(e) {
  e.preventDefault();
  const payload = {
    assetId: Number(document.getElementById('service-asset-id').value),
    serviceDate: document.getElementById('service-date').value,
    serviceType: document.getElementById('service-type').value,
    providerName: document.getElementById('service-provider').value.trim(),
    cost: parseFloat(document.getElementById('service-cost').value || 0),
    partsReplaced: document.getElementById('service-parts').value.trim(),
    notes: document.getElementById('service-notes').value.trim()
  };
  try {
    await api('/api/services', { method: 'POST', body: JSON.stringify(payload) });
    closeModal('modal-service');
    showToast('Service record logged');
    await loadAllData();
  } catch (err) {
    showToast(err.message, true);
  }
}

async function deleteService(id) {
  if (!confirm('Delete this service record?')) return;
  try {
    await api(`/api/services/${id}`, { method: 'DELETE' });
    showToast('Service record deleted');
    await loadAllData();
  } catch (err) {
    showToast(err.message, true);
  }
}

/* ==================== MAINTENANCE SCHEDULES & REMINDERS ==================== */
function renderMaintenanceTable() {
  const tbody = document.getElementById('maintenance-table-body');
  tbody.innerHTML = state.maintenance.length === 0
    ? `<tr><td colspan="7" style="text-align:center;color:var(--muted);padding:24px;">No maintenance schedules created.</td></tr>`
    : state.maintenance.map(m => {
      const badgeCls = m.reminderStatus === 'OVERDUE' ? 'badge-danger'
        : m.reminderStatus === 'DUE_SOON' ? 'badge-warning'
        : m.reminderStatus === 'PAUSED' ? 'badge-muted' : 'badge-success';
      const daysMsg = m.daysUntilDue < 0 ? `${Math.abs(m.daysUntilDue)}d overdue` : `in ${m.daysUntilDue}d`;

      return `
        <tr>
          <td>
            <strong>${escapeHtml(m.taskName)}</strong>
            <div style="font-size:12px;color:var(--muted);">${escapeHtml(m.assetName || '')}</div>
          </td>
          <td>Every ${m.intervalDays} days</td>
          <td>${m.lastCompletedDate || 'Never'}</td>
          <td><strong>${m.nextDueDate}</strong> <span style="font-size:11px;color:var(--muted);">(${daysMsg})</span></td>
          <td><span class="badge ${m.priority === 'HIGH' ? 'badge-danger' : m.priority === 'MEDIUM' ? 'badge-warning' : 'badge-info'}">${m.priority}</span></td>
          <td><span class="badge ${badgeCls}">${m.reminderStatus}</span></td>
          <td style="text-align:right;white-space:nowrap;">
            <button class="btn btn-success btn-sm" onclick="quickCompleteMaintenance(${m.id})">Complete</button>
            <button class="btn btn-secondary btn-sm" onclick="toggleMaintenance(${m.id})">${m.active ? 'Pause' : 'Resume'}</button>
            <button class="btn btn-danger btn-sm" onclick="deleteMaintenance(${m.id})">Del</button>
          </td>
        </tr>`;
    }).join('');
}

function openMaintenanceModal() {
  if (state.assets.length === 0) {
    showToast('Register a product first before scheduling maintenance', true);
    return;
  }
  const d = new Date();
  d.setDate(d.getDate() + 30);
  document.getElementById('maint-due-date').value = d.toISOString().split('T')[0];
  openModal('modal-maintenance');
}

async function saveMaintenanceSchedule(e) {
  e.preventDefault();
  const payload = {
    assetId: Number(document.getElementById('maint-asset-id').value),
    taskName: document.getElementById('maint-task').value.trim(),
    intervalDays: parseInt(document.getElementById('maint-interval').value || 90, 10),
    nextDueDate: document.getElementById('maint-due-date').value,
    reminderDaysBefore: parseInt(document.getElementById('maint-reminder-days').value || 7, 10),
    priority: document.getElementById('maint-priority').value,
    notes: document.getElementById('maint-notes').value.trim()
  };
  try {
    await api('/api/maintenance', { method: 'POST', body: JSON.stringify(payload) });
    closeModal('modal-maintenance');
    showToast('Maintenance schedule created');
    await loadAllData();
  } catch (err) {
    showToast(err.message, true);
  }
}

async function quickCompleteMaintenance(scheduleId) {
  try {
    await api(`/api/maintenance/${scheduleId}/complete`, {
      method: 'POST',
      body: JSON.stringify({ providerName: 'Routine Maintenance', cost: 0 })
    });
    showToast('Maintenance completed, logged to Service History & next due date updated!');
    await loadAllData();
  } catch (err) {
    showToast(err.message, true);
  }
}

async function toggleMaintenance(scheduleId) {
  try {
    await api(`/api/maintenance/${scheduleId}/toggle`, { method: 'PATCH' });
    await loadAllData();
  } catch (err) {
    showToast(err.message, true);
  }
}

async function deleteMaintenance(scheduleId) {
  if (!confirm('Remove this maintenance schedule?')) return;
  try {
    await api(`/api/maintenance/${scheduleId}`, { method: 'DELETE' });
    showToast('Maintenance schedule deleted');
    await loadAllData();
  } catch (err) {
    showToast(err.message, true);
  }
}

/* ==================== EXPORT & HELPERS ==================== */
function exportAssetsCsv() {
  const headers = ['ID', 'Name', 'Category', 'Brand', 'SerialNumber', 'PurchaseDate', 'PurchasePrice', 'WarrantyExpiry', 'WarrantyStatus', 'RemainingDays'];
  const lines = [headers.join(',')];
  state.assets.forEach(a => {
    lines.push([
      a.id,
      `"${(a.name || '').replace(/"/g, '""')}"`,
      `"${a.category || ''}"`,
      `"${a.brand || ''}"`,
      `"${a.serialNumber || ''}"`,
      a.purchaseDate,
      a.purchasePrice || 0,
      a.warrantyExpiryDate,
      a.warrantyStatus,
      a.remainingWarrantyDays
    ].join(','));
  });
  const blob = new Blob([lines.join('\n')], { type: 'text/csv' });
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = `smart_assets_report_${new Date().toISOString().split('T')[0]}.csv`;
  a.click();
  URL.revokeObjectURL(url);
  showToast('CSV report exported');
}

function warrantyBadge(a) {
  if (a.warrantyStatus === 'EXPIRED') return `<span class="badge badge-danger">Expired</span>`;
  if (a.warrantyStatus === 'EXPIRING_SOON') return `<span class="badge badge-warning">Expiring (${a.remainingWarrantyDays}d left)</span>`;
  return `<span class="badge badge-success">Active (${a.remainingWarrantyDays}d left)</span>`;
}

function warrantyColor(status) {
  if (status === 'EXPIRED') return 'var(--danger)';
  if (status === 'EXPIRING_SOON') return 'var(--warning)';
  return 'var(--success)';
}

function claimStatusBadge(status) {
  const cls = status === 'RESOLVED' || status === 'APPROVED' ? 'badge-success'
    : status === 'REJECTED' ? 'badge-danger'
    : status === 'IN_REVIEW' ? 'badge-warning' : 'badge-info';
  return `<span class="badge ${cls}">${escapeHtml(status)}</span>`;
}

function openModal(id) { document.getElementById(id).classList.add('open'); }
function closeModal(id) { document.getElementById(id).classList.remove('open'); }

function showToast(msg, isError = false) {
  const el = document.getElementById('toast');
  el.textContent = msg;
  el.classList.toggle('error', isError);
  el.classList.remove('hidden');
  setTimeout(() => el.classList.add('hidden'), 3500);
}

function escapeHtml(str) {
  return String(str)
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
}

/* ==================== BOOTSTRAP ==================== */
window.addEventListener('DOMContentLoaded', async () => {
  if (state.token && state.user) {
    showAppShell();
    await loadAllData();
  }
});

