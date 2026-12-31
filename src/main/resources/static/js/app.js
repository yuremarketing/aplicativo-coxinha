const state = {
  currentUser: null,
  products: [],
  users: [],
  allOrders: [],
  orders: [],
  paymentConfigs: [],
  dashboard: null,
  lastCreatedOrder: null,
  cart: new Map(), // productId -> { product, quantity }
  filters: {
    modality: '',
    category: '',
    onlyActive: true,
    search: '',
    orderStatus: ''
  }
};

const ROLE_TABS = {
  ADMIN: ['tab-catalog', 'tab-kitchen', 'tab-pendura', 'tab-b2b', 'tab-dashboard', 'tab-payments'],
  PDV: ['tab-catalog', 'tab-kitchen', 'tab-pendura'],
  COZINHA: ['tab-kitchen'],
  CUSTOMER: ['tab-catalog']
};

const PAYMENT_LABELS_FALLBACK = {
  PIX: 'PIX',
  CREDIT_CARD: 'Cartão de Crédito',
  CASH: 'Dinheiro',
  CADERNETA_PENDURA: 'Caderneta de Pendura'
};

const SUGGESTED_BRANDS = ['Visa', 'Mastercard', 'Elo', 'Amex', 'Hipercard', 'VR', 'Alelo', 'Sodexo', 'Ticket'];

function getPaymentConfig(method) {
  return state.paymentConfigs.find((c) => c.method === method) || null;
}

function getPaymentLabel(method) {
  const cfg = getPaymentConfig(method);
  if (!cfg) return PAYMENT_LABELS_FALLBACK[method] || method;
  const discount = Number(cfg.discountPercent || 0);
  const fee = Number(cfg.feePercent || 0);
  if (discount > 0) return `${cfg.displayName} (-${discount}%)`;
  if (fee > 0) return `${cfg.displayName} (+${fee}%)`;
  return cfg.displayName;
}

const ROLE_LABELS = {
  ADMIN: 'ADMIN',
  PDV: 'PDV',
  COZINHA: 'COZINHA',
  CUSTOMER: 'CLIENTE'
};

const MODALITY_LABELS = {
  FRITO_NA_HORA: 'Frito na Hora',
  CONGELADO: 'Congelado',
  COMBO_FESTA: 'Combo Festa',
  COMPLEMENTO: 'Complemento'
};

const STATUS_LABELS = {
  CREATED: 'Criado',
  CONFIRMED: 'Confirmado',
  PREPARING: 'Em Preparo',
  OUT_FOR_DELIVERY: 'Saiu p/ Entrega',
  DELIVERED: 'Entregue',
  CANCELLED: 'Cancelado'
};

const brl = new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' });
const fmt = (value) => brl.format(Number(value || 0));

function escapeHtml(str) {
  return String(str ?? '')
    .replaceAll('&', '&amp;')
    .replaceAll('<', '&lt;')
    .replaceAll('>', '&gt;')
    .replaceAll('"', '&quot;')
    .replaceAll("'", '&#39;');
}

let toastTimer = null;
function showToast(message, type = 'success') {
  const el = document.getElementById('toast');
  el.textContent = message;
  el.className = `toast toast-${type}`;
  el.hidden = false;
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => { el.hidden = true; }, 4000);
}

async function api(url, options = {}) {
  const { skipAuthRedirect = false, ...fetchOptions } = options;
  const res = await fetch(url, {
    credentials: 'same-origin',
    headers: { 'Content-Type': 'application/json', ...(fetchOptions.headers || {}) },
    ...fetchOptions
  });
  const text = await res.text();
  let data = null;
  if (text) {
    try {
      data = JSON.parse(text);
    } catch {
      data = { message: text };
    }
  }
  if (!res.ok) {
    if (res.status === 401 && !skipAuthRedirect) {
      state.currentUser = null;
      showLoginView('Sua sessão expirou ou requer autenticação. Entre novamente.');
    }
    throw new Error(data?.message || `Erro HTTP ${res.status}`);
  }
  return data;
}

/* ---------- Tabs (Modern Web Guidance) ---------- */
let selectTabFn = null;

function setupTabs() {
  const tablist = document.querySelector('[role="tablist"]');
  const tabs = [...tablist.querySelectorAll('[role="tab"]')];

  function selectTab(targetTab, focus = false) {
    for (const tab of tabs) {
      const selected = tab === targetTab;
      tab.setAttribute('aria-selected', String(selected));
      tab.tabIndex = selected ? 0 : -1;
      const panel = document.getElementById(tab.dataset.panel);
      panel.hidden = !selected;
    }
    targetTab.scrollIntoView({ block: 'nearest', inline: 'nearest' });
    if (focus) targetTab.focus();
  }

  selectTabFn = selectTab;

  tablist.addEventListener('click', (e) => {
    const tab = e.target.closest('[role="tab"]');
    if (tab && !tab.hidden) selectTab(tab);
  });

  tablist.addEventListener('keydown', (e) => {
    const visibleTabs = tabs.filter((t) => !t.hidden);
    const current = visibleTabs.indexOf(document.activeElement);
    if (current < 0 || !visibleTabs.length) return;
    let next = -1;
    if (e.key === 'ArrowRight') next = (current + 1) % visibleTabs.length;
    if (e.key === 'ArrowLeft') next = (current - 1 + visibleTabs.length) % visibleTabs.length;
    if (e.key === 'Home') next = 0;
    if (e.key === 'End') next = visibleTabs.length - 1;
    if (next >= 0) {
      e.preventDefault();
      selectTab(visibleTabs[next], true);
    }
  });
}

/* ---------- Authentication & Role-based UI ---------- */
function showLoginView(errorMessage = '') {
  document.getElementById('app-shell').hidden = true;
  document.getElementById('auth-user-bar').hidden = true;
  document.getElementById('login-view').hidden = false;
  const errEl = document.getElementById('login-error');
  if (errorMessage) {
    errEl.textContent = errorMessage;
    errEl.hidden = false;
  } else {
    errEl.textContent = '';
    errEl.hidden = true;
  }
}

function applyRoleVisibility(role) {
  const allowed = ROLE_TABS[role] || ['tab-catalog'];
  const tabs = [...document.querySelectorAll('[role="tab"]')];
  let firstVisible = null;
  for (const tab of tabs) {
    const visible = allowed.includes(tab.id);
    tab.hidden = !visible;
    const panel = document.getElementById(tab.dataset.panel);
    if (!visible) panel.hidden = true;
    if (visible && !firstVisible) firstVisible = tab;
  }
  if (firstVisible && selectTabFn) {
    selectTabFn(firstVisible);
  }
  const userSelect = document.getElementById('checkout-user');
  if (userSelect) {
    userSelect.disabled = role === 'CUSTOMER';
  }
  const isStaffPdv = role === 'ADMIN' || role === 'PDV';
  const cashierBar = document.getElementById('pdv-cashier-bar');
  if (cashierBar) cashierBar.hidden = !isStaffPdv;
  const quickUserBtn = document.getElementById('pdv-quick-user-btn');
  if (quickUserBtn) quickUserBtn.hidden = !isStaffPdv;
}

async function enterAuthenticatedApp(user) {
  state.currentUser = user;
  document.getElementById('login-view').hidden = true;
  document.getElementById('app-shell').hidden = false;
  document.getElementById('auth-user-bar').hidden = false;
  document.getElementById('auth-user-label').textContent =
    `${user.name} · ${ROLE_LABELS[user.role] || user.role}`;

  applyRoleVisibility(user.role);

  const tasks = [loadPaymentConfigs()];
  if (user.role === 'ADMIN' || user.role === 'PDV' || user.role === 'CUSTOMER') {
    tasks.push(loadCategories(), loadProducts());
  }
  if (user.role === 'ADMIN' || user.role === 'PDV') {
    tasks.push(loadUsers(), loadOrders(), loadDashboard());
  } else if (user.role === 'COZINHA') {
    tasks.push(loadOrders());
  } else if (user.role === 'CUSTOMER') {
    state.users = [user];
    renderUserSelect();
    renderCart();
  }
  if (user.role === 'ADMIN') {
    tasks.push(loadB2B());
  }

  await Promise.all(tasks);
  if (state.orders.length) renderOrders();
  if (state.dashboard && user.role === 'ADMIN') renderDashboardPanel(state.dashboard);
}

/* ---------- Dialog light-dismiss fallback ---------- */
function setupDialogFallbacks() {
  if (!('closedBy' in HTMLDialogElement.prototype)) {
    const outside = (e, dialog) => {
      const r = dialog.getBoundingClientRect();
      return e.clientX < r.left || e.clientX > r.right || e.clientY < r.top || e.clientY > r.bottom;
    };
    for (const dialog of document.querySelectorAll('dialog[closedby="any"]')) {
      let pressedOutside = false;
      dialog.addEventListener('pointerdown', (e) => { pressedOutside = outside(e, dialog); });
      dialog.addEventListener('pointerup', (e) => {
        if (pressedOutside && outside(e, dialog)) dialog.close();
      });
    }
  }

  document.querySelectorAll('[data-close-dialog]').forEach((btn) => {
    btn.addEventListener('click', () => btn.closest('dialog')?.close());
  });
}

/* ---------- Catalog & Cart ---------- */
async function loadCategories() {
  const all = await api('/api/products');
  const categories = [...new Set(all.map((p) => p.category).filter(Boolean))].sort();
  const select = document.getElementById('category-filter');
  const current = select.value;
  select.innerHTML = '<option value="">Todas</option>' +
    categories.map((c) => `<option value="${escapeHtml(c)}">${escapeHtml(c)}</option>`).join('');
  select.value = current;
}

async function loadProducts() {
  const params = new URLSearchParams();
  params.set('onlyActive', String(state.filters.onlyActive));
  if (state.filters.modality) params.set('modality', state.filters.modality);
  if (state.filters.category) params.set('category', state.filters.category);

  state.products = await api(`/api/products?${params.toString()}`);
  renderCatalog();
}

function renderCatalog() {
  const grid = document.getElementById('catalog-grid');
  const query = (state.filters.search || '').trim().toLowerCase();
  const filtered = query
    ? state.products.filter((p) => {
        const haystack = [
          p.name,
          p.category,
          p.description,
          MODALITY_LABELS[p.modality] || p.modality
        ].filter(Boolean).join(' ').toLowerCase();
        return haystack.includes(query);
      })
    : state.products;

  if (!filtered.length) {
    grid.innerHTML = '<p class="empty-state">Nenhum produto encontrado para esses filtros.</p>';
    return;
  }

  grid.innerHTML = filtered.map((p) => {
    const specs = [
      p.unitQuantity ? `${p.unitQuantity} un.` : null,
      p.unitWeightGrams ? `${p.unitWeightGrams}g/un.` : null,
      p.allergens ? `Alergênicos: ${p.allergens}` : null
    ].filter(Boolean).join(' · ');

    return `
      <article class="product-card ${p.active ? '' : 'inactive'}">
        <div>
          <div class="product-meta">
            <span class="tag tag-modality">${escapeHtml(MODALITY_LABELS[p.modality] || p.modality)}</span>
            ${p.category ? `<span class="tag">${escapeHtml(p.category)}</span>` : ''}
            ${p.active ? '' : '<span class="tag tag-inactive">Indisponível</span>'}
          </div>
          <h3 class="product-title">${escapeHtml(p.name)}</h3>
          <p class="product-desc">${escapeHtml(p.description || '')}</p>
          ${specs ? `<p class="product-specs">${escapeHtml(specs)}</p>` : ''}
        </div>
        <div class="product-footer">
          <span class="price">${fmt(p.price)}</span>
          <button type="button" class="btn-primary" data-add-product="${p.id}" ${p.active ? '' : 'disabled'}>
            + Adicionar
          </button>
        </div>
      </article>
    `;
  }).join('');
}

function addToCart(productId) {
  const product = state.products.find((p) => p.id === productId);
  if (!product || !product.active) return;
  const existing = state.cart.get(productId);
  state.cart.set(productId, { product, quantity: (existing?.quantity || 0) + 1 });
  renderCart();
}

function updateCartQty(productId, delta) {
  const entry = state.cart.get(productId);
  if (!entry) return;
  const nextQty = entry.quantity + delta;
  if (nextQty <= 0) state.cart.delete(productId);
  else entry.quantity = nextQty;
  renderCart();
}

function renderCart() {
  const list = document.getElementById('cart-items');
  const submitBtn = document.getElementById('submit-order-btn');
  const entries = [...state.cart.values()];

  if (!entries.length) {
    list.innerHTML = '<p class="empty-state">Adicione itens do cardápio para montar o pedido.</p>';
    submitBtn.disabled = true;
  } else {
    list.innerHTML = entries.map(({ product, quantity }) => `
      <div class="cart-item">
        <div>
          <strong>${escapeHtml(product.name)}</strong><br>
          <small>${fmt(product.price)} × ${quantity}</small>
        </div>
        <div class="qty-controls">
          <button type="button" class="qty-btn" data-qty-dec="${product.id}" aria-label="Diminuir">−</button>
          <span>${quantity}</span>
          <button type="button" class="qty-btn" data-qty-inc="${product.id}" aria-label="Aumentar">+</button>
        </div>
      </div>
    `).join('');
    submitBtn.disabled = !state.users.length || !document.getElementById('checkout-payment').value;
  }

  const subtotal = entries.reduce((sum, e) => sum + Number(e.product.price) * e.quantity, 0);
  const delivery = subtotal === 0 ? 0 : (subtotal >= 60 ? 0 : 7.5);
  const method = document.getElementById('checkout-payment').value;
  const cfg = getPaymentConfig(method);
  const discountPct = cfg ? Number(cfg.discountPercent || 0) : (method === 'PIX' ? 5 : 0);
  const feePct = cfg ? Number(cfg.feePercent || 0) : (method === 'CREDIT_CARD' ? 3 : 0);
  const discount = subtotal * (discountPct / 100);
  const fee = (subtotal + delivery) * (feePct / 100);
  const adjustment = fee - discount;
  const total = Math.max(0, subtotal + delivery + adjustment);

  document.getElementById('summary-subtotal').textContent = fmt(subtotal);
  document.getElementById('summary-delivery').textContent = fmt(delivery);
  document.getElementById('summary-adjustment').textContent =
    adjustment === 0 ? 'R$ 0,00' : `${adjustment > 0 ? '+' : '−'}${fmt(Math.abs(adjustment))}`;
  document.getElementById('summary-total').textContent = fmt(total);
}

async function submitOrder() {
  const userId = Number(document.getElementById('checkout-user').value);
  const paymentMethod = document.getElementById('checkout-payment').value;
  const items = [...state.cart.values()].map(({ product, quantity }) => ({
    productId: product.id,
    quantity
  }));

  try {
    const order = await api('/api/orders', {
      method: 'POST',
      body: JSON.stringify({ userId, paymentMethod, items })
    });
    state.lastCreatedOrder = order;
    const printLastBtn = document.getElementById('print-last-order-btn');
    if (printLastBtn && ['ADMIN', 'PDV'].includes(state.currentUser?.role)) {
      printLastBtn.textContent = `Imprimir Comanda #${order.id}`;
      printLastBtn.hidden = false;
    }
    state.cart.clear();
    renderCart();
    const refreshTasks = [];
    if (['ADMIN', 'PDV', 'COZINHA'].includes(state.currentUser?.role)) {
      refreshTasks.push(loadOrders());
    }
    if (['ADMIN', 'PDV'].includes(state.currentUser?.role)) {
      refreshTasks.push(loadUsers(), loadDashboard());
    }
    await Promise.all(refreshTasks);
    showToast(`Pedido #${order.id} confirmado (${fmt(order.total)})! Cozinha notificada.`);
  } catch (err) {
    showToast(err.message, 'error');
  }
}

/* ---------- Orders / Kitchen ---------- */
async function loadOrders() {
  const allOrders = await api('/api/orders');
  state.allOrders = allOrders;
  const activeCount = allOrders.filter((o) => !['DELIVERED', 'CANCELLED'].includes(o.status)).length;
  document.getElementById('kitchen-count').textContent = String(activeCount);
  state.orders = state.filters.orderStatus
    ? allOrders.filter((o) => o.status === state.filters.orderStatus)
    : allOrders;
  renderOrders();
}

function nextActionsFor(status) {
  switch (status) {
    case 'CONFIRMED':
      return [
        { target: 'PREPARING', label: 'Iniciar Preparo', cls: 'btn-primary' },
        { target: 'CANCELLED', label: 'Cancelar', cls: 'btn-danger' }
      ];
    case 'PREPARING':
      return [
        { target: 'OUT_FOR_DELIVERY', label: 'Saiu p/ Entrega', cls: 'btn-primary' },
        { target: 'CANCELLED', label: 'Cancelar', cls: 'btn-danger' }
      ];
    case 'OUT_FOR_DELIVERY':
      return [
        { target: 'DELIVERED', label: 'Marcar Entregue', cls: 'btn-primary' }
      ];
    default:
      return [];
  }
}

function renderOrders() {
  const container = document.getElementById('orders-list');
  if (!state.orders.length) {
    container.innerHTML = '<p class="empty-state">Nenhum pedido encontrado neste filtro.</p>';
    return;
  }

  container.innerHTML = state.orders.map((o) => {
    const actions = nextActionsFor(o.status);
    return `
      <article class="order-card">
        <div class="order-top">
          <strong>Pedido #${o.id} · ${escapeHtml(o.userName)}</strong>
          <span class="status-badge status-${escapeHtml(o.status)}">${escapeHtml(STATUS_LABELS[o.status] || o.status)}</span>
        </div>
        <ul class="order-items-list">
          ${(o.items || []).map((i) => `<li>${i.quantity}× ${escapeHtml(i.productName)} (${fmt(i.lineTotal)})</li>`).join('')}
        </ul>
        <div class="helper-text">
          <strong>${escapeHtml(getPaymentLabel(o.paymentMethod))}</strong> · Total: <strong>${fmt(o.total)}</strong>
        </div>
        <div class="order-actions">
          ${actions.map((a) => `
            <button type="button" class="${a.cls}" data-order-id="${o.id}" data-next-status="${a.target}">
              ${a.label}
            </button>
          `).join('')}
          <button type="button" class="btn-secondary" data-print-order="${o.id}">
            Imprimir Comanda
          </button>
        </div>
      </article>
    `;
  }).join('');
}

async function advanceOrderStatus(orderId, status) {
  try {
    const updated = await api(`/api/orders/${orderId}/status`, {
      method: 'PATCH',
      body: JSON.stringify({ status })
    });
    const refreshTasks = [loadOrders()];
    if (['ADMIN', 'PDV'].includes(state.currentUser?.role)) {
      refreshTasks.push(loadUsers(), loadDashboard());
    }
    await Promise.all(refreshTasks);
    showToast(`Pedido #${updated.id} atualizado para ${STATUS_LABELS[updated.status] || updated.status}.`);
  } catch (err) {
    showToast(err.message, 'error');
  }
}

/* ---------- Users & Caderneta de Pendura ---------- */
async function loadUsers() {
  state.users = await api('/api/users');
  renderUserSelect();
  renderPenduraTable();
  renderCart();
}

function renderUserSelect() {
  const select = document.getElementById('checkout-user');
  const previous = select.value;
  select.innerHTML = state.users.map((u) =>
    `<option value="${u.id}">${escapeHtml(u.name)} (${escapeHtml(u.email)})</option>`
  ).join('');
  if (previous && state.users.some((u) => String(u.id) === previous)) {
    select.value = previous;
  }
  updateSelectedUserCreditHint();
}

function updateSelectedUserCreditHint() {
  const id = Number(document.getElementById('checkout-user').value);
  const user = state.users.find((u) => u.id === id);
  const hint = document.getElementById('checkout-user-credit');
  if (!user) {
    hint.textContent = '';
    return;
  }
  if (user.creditLimit === undefined || user.pendingBalance === undefined) {
    hint.textContent = `Pedido vinculado à sua conta (${user.email}).`;
    return;
  }
  const available = Math.max(0, Number(user.creditLimit || 0) - Number(user.pendingBalance || 0));
  hint.textContent = `Pendura: Limite ${fmt(user.creditLimit)} · Em aberto ${fmt(user.pendingBalance)} · Disponível ${fmt(available)}`;
}

function renderPenduraTable() {
  const tbody = document.getElementById('pendura-tbody');
  const totalLimit = state.users.reduce((s, u) => s + Number(u.creditLimit || 0), 0);
  const totalPending = state.users.reduce((s, u) => s + Number(u.pendingBalance || 0), 0);

  document.getElementById('kpi-users-count').textContent = String(state.users.length);
  document.getElementById('kpi-total-limit').textContent = fmt(totalLimit);
  document.getElementById('kpi-total-pending').textContent = fmt(totalPending);

  const isAdmin = state.currentUser?.role === 'ADMIN';
  tbody.innerHTML = state.users.map((u) => {
    const available = Math.max(0, Number(u.creditLimit || 0) - Number(u.pendingBalance || 0));
    return `
      <tr>
        <td><strong>${escapeHtml(u.name)}</strong><br><small>${escapeHtml(u.email)}</small></td>
        <td>${escapeHtml(u.phone || '—')}</td>
        <td>${fmt(u.creditLimit)}</td>
        <td><strong>${fmt(u.pendingBalance)}</strong></td>
        <td>${fmt(available)}</td>
        <td>
          <div class="table-actions">
            ${isAdmin ? `<button type="button" class="btn-secondary" data-pendura-limit="${u.id}">Ajustar Limite</button>` : ''}
            <button type="button" class="btn-primary" data-pendura-settle="${u.id}" ${Number(u.pendingBalance) > 0 ? '' : 'disabled'}>
              Quitar Saldo
            </button>
          </div>
        </td>
      </tr>
    `;
  }).join('');
}

function openPenduraModal(userId, actionType) {
  const user = state.users.find((u) => u.id === userId);
  if (!user) return;
  const dialog = document.getElementById('dialog-pendura-action');
  document.getElementById('pendura-user-id').value = String(userId);
  document.getElementById('pendura-action-type').value = actionType;
  const amountInput = document.getElementById('pendura-amount');

  if (actionType === 'limit') {
    document.getElementById('dialog-pendura-title').textContent = `Ajustar Limite — ${user.name}`;
    document.getElementById('dialog-pendura-subtitle').textContent =
      `Limite atual: ${fmt(user.creditLimit)} · Saldo em aberto: ${fmt(user.pendingBalance)}`;
    document.getElementById('pendura-amount-label').textContent = 'Novo limite de crédito (R$)';
    amountInput.min = '0';
    amountInput.value = Number(user.creditLimit || 0).toFixed(2);
  } else {
    document.getElementById('dialog-pendura-title').textContent = `Quitar Pendura — ${user.name}`;
    document.getElementById('dialog-pendura-subtitle').textContent =
      `Saldo devedor atual: ${fmt(user.pendingBalance)}`;
    document.getElementById('pendura-amount-label').textContent = 'Valor pago pelo cliente (R$)';
    amountInput.min = '0.01';
    amountInput.value = Number(user.pendingBalance || 0).toFixed(2);
  }

  dialog.showModal();
}

/* ---------- Event Wiring ---------- */
function wireEvents() {
  document.querySelectorAll('[data-modality]').forEach((btn) => {
    btn.addEventListener('click', () => {
      document.querySelectorAll('[data-modality]').forEach((b) => b.classList.remove('active'));
      btn.classList.add('active');
      state.filters.modality = btn.dataset.modality;
      loadProducts();
    });
  });

  document.getElementById('category-filter').addEventListener('change', (e) => {
    state.filters.category = e.target.value;
    loadProducts();
  });

  document.getElementById('only-active-filter').addEventListener('change', (e) => {
    state.filters.onlyActive = e.target.checked;
    loadProducts();
  });

  document.getElementById('catalog-search')?.addEventListener('input', (e) => {
    state.filters.search = e.target.value;
    renderCatalog();
  });

  document.getElementById('catalog-grid').addEventListener('click', (e) => {
    const btn = e.target.closest('[data-add-product]');
    if (btn) addToCart(Number(btn.dataset.addProduct));
  });

  document.getElementById('cart-items').addEventListener('click', (e) => {
    const inc = e.target.closest('[data-qty-inc]');
    const dec = e.target.closest('[data-qty-dec]');
    if (inc) updateCartQty(Number(inc.dataset.qtyInc), 1);
    if (dec) updateCartQty(Number(dec.dataset.qtyDec), -1);
  });

  document.getElementById('clear-cart-btn').addEventListener('click', () => {
    state.cart.clear();
    renderCart();
  });

  document.getElementById('checkout-user').addEventListener('change', updateSelectedUserCreditHint);
  document.getElementById('checkout-payment').addEventListener('change', () => {
    renderCheckoutPaymentBrands();
    renderCart();
  });
  document.getElementById('submit-order-btn').addEventListener('click', submitOrder);

  document.querySelectorAll('[data-order-status]').forEach((btn) => {
    btn.addEventListener('click', () => {
      document.querySelectorAll('[data-order-status]').forEach((b) => b.classList.remove('active'));
      btn.classList.add('active');
      state.filters.orderStatus = btn.dataset.orderStatus;
      loadOrders();
    });
  });

  document.getElementById('refresh-orders-btn').addEventListener('click', loadOrders);

  document.getElementById('orders-list').addEventListener('click', (e) => {
    const btn = e.target.closest('[data-next-status]');
    if (btn) advanceOrderStatus(Number(btn.dataset.orderId), btn.dataset.nextStatus);
    const printBtn = e.target.closest('[data-print-order]');
    if (printBtn) {
      const orderId = Number(printBtn.dataset.printOrder);
      const found = state.allOrders.find((o) => o.id === orderId) || state.orders.find((o) => o.id === orderId);
      if (found) openOrderReceiptModal(found);
    }
  });

  document.getElementById('pendura-tbody').addEventListener('click', (e) => {
    const limitBtn = e.target.closest('[data-pendura-limit]');
    const settleBtn = e.target.closest('[data-pendura-settle]');
    if (limitBtn) openPenduraModal(Number(limitBtn.dataset.penduraLimit), 'limit');
    if (settleBtn) openPenduraModal(Number(settleBtn.dataset.penduraSettle), 'settle');
  });

  const openNewCustomerModal = () => {
    const form = document.getElementById('form-new-user');
    form.reset();
    const isAdmin = state.currentUser?.role === 'ADMIN';
    const limitGroup = document.getElementById('new-user-limit-group');
    const limitInput = document.getElementById('new-user-limit');
    if (limitGroup) limitGroup.hidden = !isAdmin;
    if (limitInput) {
      limitInput.disabled = !isAdmin;
      limitInput.value = '0.00';
    }
    document.getElementById('dialog-new-user').showModal();
  };

  document.getElementById('open-new-user-btn').addEventListener('click', openNewCustomerModal);
  document.getElementById('pdv-quick-user-btn')?.addEventListener('click', openNewCustomerModal);

  document.getElementById('form-new-user').addEventListener('submit', async (e) => {
    e.preventDefault();
    const form = e.currentTarget;
    const isAdmin = state.currentUser?.role === 'ADMIN';
    try {
      const created = await api('/api/users', {
        method: 'POST',
        body: JSON.stringify({
          name: form.name.value.trim(),
          email: form.email.value.trim(),
          phone: form.phone.value.trim(),
          userType: 'CUSTOMER',
          creditLimit: isAdmin ? Number(form.creditLimit.value || 0) : 0
        })
      });
      document.getElementById('dialog-new-user').close();
      await loadUsers();
      if (created?.id) {
        const select = document.getElementById('checkout-user');
        select.value = String(created.id);
        updateSelectedUserCreditHint();
      }
      showToast('Cliente cadastrado com sucesso!');
    } catch (err) {
      showToast(err.message, 'error');
    }
  });

  document.getElementById('form-pendura-action').addEventListener('submit', async (e) => {
    e.preventDefault();
    const userId = Number(document.getElementById('pendura-user-id').value);
    const type = document.getElementById('pendura-action-type').value;
    const value = Number(document.getElementById('pendura-amount').value);

    try {
      if (type === 'limit') {
        await api(`/api/users/${userId}/credit-limit`, {
          method: 'PATCH',
          body: JSON.stringify({ creditLimit: value })
        });
        showToast('Limite atualizado com sucesso!');
      } else {
        await api(`/api/users/${userId}/pendura/settle`, {
          method: 'POST',
          body: JSON.stringify({ amount: value })
        });
        showToast('Quitação registrada com sucesso!');
      }
      document.getElementById('dialog-pendura-action').close();
      await Promise.all([loadUsers(), loadDashboard()]);
    } catch (err) {
      showToast(err.message, 'error');
    }
  });

  document.getElementById('refresh-b2b-btn')?.addEventListener('click', loadB2B);

  document.getElementById('batches-tbody')?.addEventListener('click', async (e) => {
    const dispatchBtn = e.target.closest('[data-dispatch-batch]');
    const labelBtn = e.target.closest('[data-nutrition-product]');
    if (dispatchBtn) {
      const batchId = Number(dispatchBtn.dataset.dispatchBatch);
      const batchCode = dispatchBtn.dataset.batchCode || `#${batchId}`;
      const available = Number(dispatchBtn.dataset.batchAvailable || 1);
      document.getElementById('dispatch-batch-id').value = String(batchId);
      document.getElementById('dialog-batch-dispatch-title').textContent = `Despachar Lote ${batchCode}`;
      document.getElementById('dialog-batch-dispatch-subtitle').textContent =
        `Saldo disponível: ${available} pacote(s).`;
      const qtyInput = document.getElementById('dispatch-quantity');
      qtyInput.max = String(available);
      qtyInput.value = String(Math.min(10, available));
      document.getElementById('dispatch-destination').value = '';
      document.getElementById('dialog-batch-dispatch').showModal();
    }
    if (labelBtn) {
      const productId = Number(labelBtn.dataset.nutritionProduct);
      try {
        const label = await api(`/api/products/${productId}/nutrition-label`);
        document.getElementById('dialog-nutrition-title').textContent = `Rótulo — ${label.productName}`;
        document.getElementById('nutrition-content').innerHTML = `
          <p><strong>Porção:</strong> ${escapeHtml(label.portionDescription)}</p>
          <p><strong>Valor energético:</strong> ${escapeHtml(label.energyKcal)} kcal</p>
          <p><strong>Carboidratos:</strong> ${escapeHtml(label.carbsGrams)} g · <strong>Proteínas:</strong> ${escapeHtml(label.proteinsGrams)} g · <strong>Gorduras totais:</strong> ${escapeHtml(label.totalFatGrams)} g · <strong>Sódio:</strong> ${escapeHtml(label.sodiumMg)} mg</p>
          <p><strong>Alergênicos:</strong> ${escapeHtml(label.allergens || 'Não informado')}</p>
          <p><strong>Conservação:</strong> ${escapeHtml(label.storageInstructions)}</p>
        `;
        document.getElementById('dialog-nutrition').showModal();
      } catch (err) {
        showToast(err.message, 'error');
      }
    }
  });

  document.getElementById('form-batch-dispatch')?.addEventListener('submit', async (e) => {
    e.preventDefault();
    const batchId = Number(document.getElementById('dispatch-batch-id').value);
    const quantity = Number(document.getElementById('dispatch-quantity').value);
    const destination = document.getElementById('dispatch-destination').value.trim();
    try {
      const updated = await api(`/api/batches/${batchId}/dispatch`, {
        method: 'POST',
        body: JSON.stringify({ quantity, destination: destination || 'Despacho B2B' })
      });
      document.getElementById('dialog-batch-dispatch').close();
      await Promise.all([loadB2B(), loadDashboard()]);
      showToast(`Despacho de ${quantity} pacote(s) no lote ${updated.batchCode} registrado! Saldo: ${updated.availableQuantity}.`);
    } catch (err) {
      showToast(err.message, 'error');
    }
  });

  document.getElementById('refresh-dashboard-btn')?.addEventListener('click', loadDashboard);
  document.getElementById('refresh-payments-btn')?.addEventListener('click', loadPaymentConfigs);
  document.getElementById('open-cash-closing-btn')?.addEventListener('click', openCashClosingModal);
  document.getElementById('print-last-order-btn')?.addEventListener('click', () => {
    if (state.lastCreatedOrder) openOrderReceiptModal(state.lastCreatedOrder);
  });
  document.getElementById('confirm-print-receipt-btn')?.addEventListener('click', () => {
    window.print();
  });
  document.getElementById('print-cash-closing-btn')?.addEventListener('click', () => {
    window.print();
  });

  wirePaymentConfigEvents();
}

/* ---------- Gestão de Formas de Pagamento, Taxas/Descontos & Bandeiras (Issue #23) ---------- */
async function loadPaymentConfigs() {
  state.paymentConfigs = await api('/api/payment-configs');
  renderCheckoutPaymentOptions();
  renderCart();
  if (state.currentUser?.role === 'ADMIN') {
    renderPaymentConfigCards();
  }
}

function renderCheckoutPaymentOptions() {
  const select = document.getElementById('checkout-payment');
  if (!select) return;
  const previous = select.value;
  const enabledConfigs = state.paymentConfigs.filter((c) => c.enabled);
  if (!enabledConfigs.length) {
    select.innerHTML = '<option value="">Nenhuma forma de pagamento ativa</option>';
  } else {
    select.innerHTML = enabledConfigs.map((c) => {
      const discount = Number(c.discountPercent || 0);
      const fee = Number(c.feePercent || 0);
      let suffix = ' (0%)';
      if (discount > 0) suffix = ` (-${discount}% desconto)`;
      else if (fee > 0) suffix = ` (+${fee}% taxa)`;
      return `<option value="${escapeHtml(c.method)}">${escapeHtml(c.displayName + suffix)}</option>`;
    }).join('');
    if (previous && enabledConfigs.some((c) => c.method === previous)) {
      select.value = previous;
    }
  }
  renderCheckoutPaymentBrands();
}

function renderCheckoutPaymentBrands() {
  const wrap = document.getElementById('checkout-payment-brands');
  const select = document.getElementById('checkout-payment');
  if (!wrap || !select) return;
  const cfg = getPaymentConfig(select.value);
  const brands = cfg?.acceptedBrands || [];
  if (!brands.length) {
    wrap.hidden = true;
    wrap.innerHTML = '';
    return;
  }
  wrap.hidden = false;
  wrap.innerHTML = `<span class="helper-text" style="margin:0;">Bandeiras:</span>` +
    brands.map((b) => `<span class="brand-pill-info">${escapeHtml(b)}</span>`).join('');
}

function renderPaymentConfigCards() {
  const grid = document.getElementById('payment-configs-grid');
  if (!grid) return;
  if (!state.paymentConfigs.length) {
    grid.innerHTML = '<p class="empty-state">Nenhuma forma de pagamento encontrada.</p>';
    return;
  }

  grid.innerHTML = state.paymentConfigs.map((cfg) => {
    const brands = cfg.acceptedBrands || [];
    const brandsLower = new Set(brands.map((b) => b.toLowerCase()));
    const customBrands = brands.filter((b) => !SUGGESTED_BRANDS.some((s) => s.toLowerCase() === b.toLowerCase()));
    const allChipOptions = [...SUGGESTED_BRANDS, ...customBrands];

    return `
      <form class="payment-config-card ${cfg.enabled ? '' : 'is-disabled'}" data-payment-form="${escapeHtml(cfg.method)}">
        <div class="payment-card-head">
          <div>
            <h3>${escapeHtml(cfg.displayName)}</h3>
            <small class="helper-text">${escapeHtml(cfg.method)}</small>
          </div>
          <label class="switch-field">
            <input type="checkbox" switch role="switch" data-pc-enabled ${cfg.enabled ? 'checked' : ''}>
            <span data-pc-enabled-label>${cfg.enabled ? 'Ativo' : 'Desativado'}</span>
          </label>
        </div>

        <div class="form-group" style="margin-bottom:0;">
          <label for="pc-name-${escapeHtml(cfg.method)}">Nome exibido no PDV</label>
          <input id="pc-name-${escapeHtml(cfg.method)}" type="text" maxlength="80" required data-pc-name value="${escapeHtml(cfg.displayName)}">
        </div>

        <div class="payment-rates-row">
          <div class="form-group" style="margin-bottom:0;">
            <label for="pc-discount-${escapeHtml(cfg.method)}">Desconto (%)</label>
            <input id="pc-discount-${escapeHtml(cfg.method)}" type="number" step="0.1" min="0" max="100" required data-pc-discount value="${Number(cfg.discountPercent || 0).toFixed(2)}">
          </div>
          <div class="form-group" style="margin-bottom:0;">
            <label for="pc-fee-${escapeHtml(cfg.method)}">Taxa (%)</label>
            <input id="pc-fee-${escapeHtml(cfg.method)}" type="number" step="0.1" min="0" max="100" required data-pc-fee value="${Number(cfg.feePercent || 0).toFixed(2)}">
          </div>
        </div>

        <div>
          <span class="brand-section-label">Bandeiras aceitas (clique para ativar/desativar)</span>
          <div class="brand-chips" data-pc-brands-list>
            ${allChipOptions.map((brand) => {
              const active = brandsLower.has(brand.toLowerCase());
              return `<button type="button" class="brand-chip ${active ? 'active' : ''}" data-brand-toggle="${escapeHtml(brand)}" aria-pressed="${String(active)}">${escapeHtml(brand)}</button>`;
            }).join('')}
          </div>
          <div class="brand-add-row">
            <input type="text" maxlength="40" placeholder="Outra bandeira (ex.: Pluxee, Ben)" data-pc-new-brand aria-label="Adicionar bandeira personalizada">
            <button type="button" class="btn-secondary" data-pc-add-brand>+ Adicionar</button>
          </div>
        </div>

        <button type="submit" class="btn-primary btn-block">Salvar Configuração</button>
      </form>
    `;
  }).join('');
}

function wirePaymentConfigEvents() {
  const grid = document.getElementById('payment-configs-grid');
  if (!grid) return;

  grid.addEventListener('change', (e) => {
    const toggle = e.target.closest('[data-pc-enabled]');
    if (toggle) {
      const card = toggle.closest('[data-payment-form]');
      const label = card?.querySelector('[data-pc-enabled-label]');
      if (label) label.textContent = toggle.checked ? 'Ativo' : 'Desativado';
      card?.classList.toggle('is-disabled', !toggle.checked);
    }
  });

  // UX mútua: ao informar desconto > 0, zera taxa automaticamente (e vice-versa)
  grid.addEventListener('input', (e) => {
    const discountInput = e.target.closest('[data-pc-discount]');
    const feeInput = e.target.closest('[data-pc-fee]');
    if (discountInput && Number(discountInput.value) > 0) {
      const feeEl = discountInput.closest('[data-payment-form]')?.querySelector('[data-pc-fee]');
      if (feeEl && Number(feeEl.value) > 0) feeEl.value = '0.00';
    }
    if (feeInput && Number(feeInput.value) > 0) {
      const discEl = feeInput.closest('[data-payment-form]')?.querySelector('[data-pc-discount]');
      if (discEl && Number(discEl.value) > 0) discEl.value = '0.00';
    }
  });

  grid.addEventListener('click', (e) => {
    const chip = e.target.closest('[data-brand-toggle]');
    if (chip) {
      const nextActive = !chip.classList.contains('active');
      chip.classList.toggle('active', nextActive);
      chip.setAttribute('aria-pressed', String(nextActive));
      return;
    }

    const addBtn = e.target.closest('[data-pc-add-brand]');
    if (addBtn) {
      const card = addBtn.closest('[data-payment-form]');
      const input = card?.querySelector('[data-pc-new-brand]');
      const list = card?.querySelector('[data-pc-brands-list]');
      const raw = (input?.value || '').trim();
      if (!raw || !list) return;
      const tokens = raw.split(',').map((t) => t.trim()).filter(Boolean);
      for (const brand of tokens) {
        if (brand.length > 40) {
          showToast('Nome da bandeira deve ter no máximo 40 caracteres.', 'error');
          continue;
        }
        const existing = [...list.querySelectorAll('[data-brand-toggle]')]
          .find((b) => b.dataset.brandToggle.toLowerCase() === brand.toLowerCase());
        if (existing) {
          existing.classList.add('active');
          existing.setAttribute('aria-pressed', 'true');
        } else {
          const btn = document.createElement('button');
          btn.type = 'button';
          btn.className = 'brand-chip active';
          btn.dataset.brandToggle = brand;
          btn.setAttribute('aria-pressed', 'true');
          btn.textContent = brand;
          list.appendChild(btn);
        }
      }
      input.value = '';
    }
  });

  grid.addEventListener('submit', async (e) => {
    const form = e.target.closest('[data-payment-form]');
    if (!form) return;
    e.preventDefault();
    const method = form.dataset.paymentForm;
    const displayName = form.querySelector('[data-pc-name]').value.trim();
    const enabled = form.querySelector('[data-pc-enabled]').checked;
    const discountPercent = Number(form.querySelector('[data-pc-discount]').value || 0);
    const feePercent = Number(form.querySelector('[data-pc-fee]').value || 0);
    const acceptedBrands = [...form.querySelectorAll('[data-brand-toggle].active')]
      .map((b) => b.dataset.brandToggle);

    try {
      const updated = await api(`/api/payment-configs/${encodeURIComponent(method)}`, {
        method: 'PUT',
        body: JSON.stringify({ displayName, enabled, discountPercent, feePercent, acceptedBrands })
      });
      await loadPaymentConfigs();
      if (state.orders.length) renderOrders();
      if (state.dashboard && state.currentUser?.role === 'ADMIN') {
        renderDashboardPanel(state.dashboard);
      }
      showToast(`Configuração de '${updated.displayName}' salva com sucesso!`);
    } catch (err) {
      showToast(err.message, 'error');
    }
  });
}

/* ---------- Dashboard Gerencial, Fechamento de Caixa & Comanda Imprimível ---------- */
async function loadDashboard() {
  if (!['ADMIN', 'PDV'].includes(state.currentUser?.role)) return;
  const summary = await api('/api/dashboard/summary');
  state.dashboard = summary;
  renderPdvCashierBar(summary);
  if (state.currentUser?.role === 'ADMIN') {
    renderDashboardPanel(summary);
  }
}

function renderPdvCashierBar(summary) {
  const revEl = document.getElementById('pdv-today-revenue');
  const ordEl = document.getElementById('pdv-today-orders');
  if (revEl) revEl.textContent = fmt(summary.todayRevenue);
  if (ordEl) {
    ordEl.textContent = `${summary.todayOrdersCount} pedido(s) válido(s) hoje`;
  }
}

function renderDashboardPanel(summary) {
  document.getElementById('dash-total-revenue').textContent = fmt(summary.totalRevenue);
  document.getElementById('dash-orders-caption').textContent =
    `${summary.validOrdersCount} pedido(s) válido(s)`;
  document.getElementById('dash-today-revenue').textContent = fmt(summary.todayRevenue);
  document.getElementById('dash-today-caption').textContent =
    `${summary.todayOrdersCount} pedido(s) em ${summary.referenceDate}`;
  document.getElementById('dash-avg-ticket').textContent = fmt(summary.averageTicket);
  document.getElementById('dash-kitchen-caption').textContent =
    `${summary.activeKitchenOrdersCount} ativo(s) na fila`;
  document.getElementById('dash-pending-caderneta').textContent = fmt(summary.totalPendingCaderneta);
  document.getElementById('dash-cancelled-caption').textContent =
    `${summary.cancelledOrdersCount} cancelado(s)`;
  document.getElementById('dash-expiring-count').textContent = String(summary.expiringBatchesCount);

  const barsEl = document.getElementById('dash-payment-bars');
  barsEl.innerHTML = (summary.paymentBreakdown || []).map((item) => {
    const pct = Math.min(100, Math.max(0, Number(item.sharePercent || 0)));
    return `
      <div class="payment-bar-row">
        <div class="payment-bar-head">
          <span><strong>${escapeHtml(getPaymentLabel(item.method))}</strong> (${item.ordersCount})</span>
          <span><strong>${fmt(item.totalAmount)}</strong> · ${pct.toFixed(1)}%</span>
        </div>
        <div class="payment-bar-track">
          <div class="payment-bar-fill" style="width: ${pct}%;"></div>
        </div>
      </div>
    `;
  }).join('');

  const expEl = document.getElementById('dash-expiring-list');
  if (!summary.expiringBatches?.length) {
    expEl.innerHTML = '<p class="empty-state">Nenhum lote congelado próximo do vencimento nos próximos 30 dias.</p>';
  } else {
    expEl.innerHTML = summary.expiringBatches.map((b) => `
      <div class="expiring-item">
        <div>
          <strong>${escapeHtml(b.batchCode)}</strong> · ${escapeHtml(b.productName)}<br>
          <small>Unidade: ${escapeHtml(b.originUnitCode)} · Saldo: ${b.availableQuantity} pct.</small>
        </div>
        <span class="status-badge status-PREPARING">Vence ${escapeHtml(b.expirationDate)}</span>
      </div>
    `).join('');
  }

  const abcTbody = document.getElementById('abc-tbody');
  if (!summary.abcCurve?.length) {
    abcTbody.innerHTML = '<tr><td colspan="8" class="empty-state">Nenhuma venda válida registrada ainda para compor a Curva ABC.</td></tr>';
  } else {
    abcTbody.innerHTML = summary.abcCurve.map((row, idx) => `
      <tr>
        <td>${idx + 1}</td>
        <th scope="row">${escapeHtml(row.productName)}</th>
        <td>${escapeHtml(row.category || '—')}</td>
        <td>${row.quantitySold}</td>
        <td><strong>${fmt(row.revenue)}</strong></td>
        <td>${Number(row.revenueSharePercent || 0).toFixed(2)}%</td>
        <td>${Number(row.cumulativeSharePercent || 0).toFixed(2)}%</td>
        <td><span class="abc-badge abc-${escapeHtml(row.classification)}">Classe ${escapeHtml(row.classification)}</span></td>
      </tr>
    `).join('');
  }
}

function buildOrderReceiptHtml(order) {
  const createdStr = order.createdAt
    ? new Date(order.createdAt).toLocaleString('pt-BR')
    : new Date().toLocaleString('pt-BR');
  const lines = (order.items || []).map((i) => `
    <li>
      <span>${Number(i.quantity)}x ${escapeHtml(i.productName)}</span>
      <span>${escapeHtml(fmt(i.lineTotal))}</span>
    </li>
  `).join('');

  const discountVal = Number(order.discount || 0);
  const feeVal = Number(order.fee || 0);

  return `
    <div class="receipt-sheet">
      <h2>COXINHA DELIVERY</h2>
      <div class="receipt-meta">
        <div><strong>COMANDA DE PEDIDO #${escapeHtml(order.id)}</strong></div>
        <div>Data/Hora: ${escapeHtml(createdStr)}</div>
        <div>Cliente: ${escapeHtml(order.userName || '')}</div>
        <div>Status: ${escapeHtml(STATUS_LABELS[order.status] || order.status)}</div>
      </div>
      <ul class="receipt-lines">${lines}</ul>
      <div class="receipt-totals">
        <div><span>Subtotal</span><span>${escapeHtml(fmt(order.subtotal))}</span></div>
        <div><span>Taxa de Entrega</span><span>${escapeHtml(fmt(order.deliveryFee))}</span></div>
        ${discountVal > 0 ? `<div><span>Desconto</span><span>- ${escapeHtml(fmt(discountVal))}</span></div>` : ''}
        ${feeVal > 0 ? `<div><span>Acrescimo</span><span>+ ${escapeHtml(fmt(feeVal))}</span></div>` : ''}
        <div class="receipt-grand-total"><span>TOTAL</span><span>${escapeHtml(fmt(order.total))}</span></div>
        <div><span>Pagamento</span><span>${escapeHtml(getPaymentLabel(order.paymentMethod))}</span></div>
      </div>
    </div>
  `;
}

function syncPrintArea(html) {
  const printArea = document.getElementById('print-receipt-area');
  if (printArea) {
    printArea.innerHTML = html;
  }
}

function openOrderReceiptModal(order) {
  const html = buildOrderReceiptHtml(order);
  document.getElementById('receipt-preview-content').innerHTML = html;
  syncPrintArea(html);
  document.getElementById('dialog-receipt').showModal();
}

async function openCashClosingModal() {
  try {
    await loadDashboard();
    const s = state.dashboard;
    if (!s) return;
    const rows = (s.todayPaymentBreakdown || []).map((item) => `
      <li>
        <span>${escapeHtml(getPaymentLabel(item.method))} (${item.ordersCount})</span>
        <span>${escapeHtml(fmt(item.totalAmount))}</span>
      </li>
    `).join('');

    const html = `
      <div class="receipt-sheet">
        <h2>FECHAMENTO DE CAIXA</h2>
        <div class="receipt-meta">
          <div>Data de Referencia: <strong>${escapeHtml(s.referenceDate)}</strong></div>
          <div>Operador: ${escapeHtml(state.currentUser?.name || '')}</div>
        </div>
        <ul class="receipt-lines">${rows}</ul>
        <div class="receipt-totals">
          <div><span>Pedidos Validos Hoje</span><span>${s.todayOrdersCount}</span></div>
          <div><span>Fila Ativa na Cozinha</span><span>${s.activeKitchenOrdersCount}</span></div>
          <div><span>Saldo Total em Pendura</span><span>${escapeHtml(fmt(s.totalPendingCaderneta))}</span></div>
          <div class="receipt-grand-total"><span>CAIXA DO DIA</span><span>${escapeHtml(fmt(s.todayRevenue))}</span></div>
        </div>
      </div>
    `;
    document.getElementById('cash-closing-content').innerHTML = html;
    syncPrintArea(html);
    document.getElementById('dialog-cash-closing').showModal();
  } catch (err) {
    showToast(err.message, 'error');
  }
}

async function loadB2B() {
  const [batches, units] = await Promise.all([api('/api/batches'), api('/api/units')]);
  const batchesTbody = document.getElementById('batches-tbody');
  const unitsTbody = document.getElementById('units-tbody');

  if (batchesTbody) {
    batchesTbody.innerHTML = batches.map((b) => `
      <tr>
        <td><strong>${escapeHtml(b.batchCode)}</strong><br><small>${escapeHtml(b.storageTempCelsius)}°C</small></td>
        <td>${escapeHtml(b.productName)}</td>
        <td>${escapeHtml(b.originUnitCode)}</td>
        <td>${escapeHtml(b.expirationDate)}</td>
        <td><strong>${escapeHtml(b.availableQuantity)}</strong> / ${escapeHtml(b.initialQuantity)}</td>
        <td><span class="status-badge status-${b.status === 'DISPONIVEL' ? 'DELIVERED' : 'CANCELLED'}">${escapeHtml(b.status)}</span></td>
        <td>
          <div class="table-actions">
            <button type="button" class="btn-primary" data-dispatch-batch="${b.id}" data-batch-code="${escapeHtml(b.batchCode)}" data-batch-available="${b.availableQuantity}" ${b.availableQuantity > 0 && b.status === 'DISPONIVEL' ? '' : 'disabled'}>Despachar</button>
            <button type="button" class="btn-secondary" data-nutrition-product="${b.productId}">Rótulo</button>
          </div>
        </td>
      </tr>
    `).join('');
  }

  if (unitsTbody) {
    unitsTbody.innerHTML = units.map((u) => `
      <tr>
        <td><strong>${escapeHtml(u.code)}</strong></td>
        <td>${escapeHtml(u.name)}</td>
        <td>${escapeHtml(u.unitType)}</td>
        <td>${escapeHtml(u.city)} / ${escapeHtml(u.state)}</td>
        <td><span class="status-badge ${u.active ? 'status-DELIVERED' : 'status-CANCELLED'}">${u.active ? 'ATIVA' : 'INATIVA'}</span></td>
      </tr>
    `).join('');
  }
}

function wireAuthEvents() {
  const form = document.getElementById('form-login');
  const passwordInput = document.getElementById('login-password');
  const toggleBtn = document.getElementById('toggle-password-btn');
  const logoutBtn = document.getElementById('logout-btn');

  toggleBtn?.addEventListener('click', () => {
    const revealing = passwordInput.type === 'password';
    passwordInput.type = revealing ? 'text' : 'password';
    toggleBtn.setAttribute('aria-pressed', String(revealing));
    toggleBtn.textContent = revealing ? 'Ocultar' : 'Mostrar';
    toggleBtn.setAttribute('aria-label', revealing ? 'Ocultar senha' : 'Mostrar senha');
  });

  form?.addEventListener('submit', async (e) => {
    e.preventDefault();
    const errEl = document.getElementById('login-error');
    const submitBtn = document.getElementById('login-submit-btn');
    errEl.hidden = true;
    submitBtn.disabled = true;

    try {
      const user = await api('/api/auth/login', {
        method: 'POST',
        skipAuthRedirect: true,
        body: JSON.stringify({
          email: form.email.value.trim(),
          password: form.password.value
        })
      });
      form.reset();
      if (passwordInput.type === 'text') {
        passwordInput.type = 'password';
        toggleBtn?.setAttribute('aria-pressed', 'false');
        if (toggleBtn) toggleBtn.textContent = 'Mostrar';
      }
      await enterAuthenticatedApp(user);
      showToast(`Bem-vindo(a), ${user.name}!`);
    } catch (err) {
      errEl.textContent = err.message || 'Falha ao autenticar.';
      errEl.hidden = false;
    } finally {
      submitBtn.disabled = false;
    }
  });

  logoutBtn?.addEventListener('click', async () => {
    try {
      await api('/api/auth/logout', { method: 'POST', skipAuthRedirect: true });
    } catch {
      // ignora erro de rede ao limpar sessão local
    }
    state.currentUser = null;
    state.users = [];
    state.allOrders = [];
    state.orders = [];
    state.dashboard = null;
    state.lastCreatedOrder = null;
    const printLastBtn = document.getElementById('print-last-order-btn');
    if (printLastBtn) printLastBtn.hidden = true;
    syncPrintArea('');
    state.cart.clear();
    renderCart();
    showLoginView();
    showToast('Sessão encerrada com sucesso.');
  });
}

async function init() {
  setupTabs();
  setupDialogFallbacks();
  wireAuthEvents();
  wireEvents();
  try {
    const user = await api('/api/auth/me', { skipAuthRedirect: true });
    await enterAuthenticatedApp(user);
  } catch {
    showLoginView();
  }
}

init();
