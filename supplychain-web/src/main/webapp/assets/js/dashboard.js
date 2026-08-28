const token = sessionStorage.getItem('token');
if (!token) window.location.href = 'login.jsp';

function decodeRoles(jwt) {
    try {
        const payload = jwt.split('.')[1];
        const json = atob(payload.replace(/-/g, '+').replace(/_/g, '/'));
        const claims = JSON.parse(json);
        return (claims.roles || '').split(',').map(r => r.trim()).filter(Boolean);
    } catch (e) {
        return [];
    }
}

const myRoles = decodeRoles(token);

function hasAnyRole(rolesCsv) {
    const required = rolesCsv.split(',').map(r => r.trim());
    return required.some(r => myRoles.includes(r));
}

function applyRoleVisibility() {
    document.querySelectorAll('[data-roles]').forEach(el => {
        if (!hasAnyRole(el.getAttribute('data-roles'))) {
            el.style.display = 'none';
        }
    });
    const roleLine = document.getElementById('roleLine');
    if (roleLine) {
        roleLine.textContent = 'LOGISTICS CONSOLE // ' + (myRoles.join(', ') || 'UNKNOWN ROLE');
    }
}

function canSee(rolesCsv) {
    return hasAnyRole(rolesCsv);
}

function authHeaders() {
    return { 'Authorization': 'Bearer ' + token, 'Content-Type': 'application/json' };
}

function logout() {
    sessionStorage.removeItem('token');
    window.location.href = 'login.jsp';
}

async function loadShipments() {
    const res = await fetch('api/shipments', { headers: authHeaders() });
    if (res.status === 401) return logout();
    const body = document.getElementById('shipmentsBody');
    const canClearCustoms = hasAnyRole('COORDINATOR,CUSTOMS_AGENT');
    const shipments = await res.json();
    body.innerHTML = shipments.length
        ? ''
        : '<tr><td colspan="7" class="alert-empty">No shipments logged yet</td></tr>';
    shipments.forEach(s => {
        // was shown regardless of status — clearing an already-cleared or
        // delivered shipment doesn't mean anything, so only offer the
        // action while it's still meaningful to take.
        const clearable = s.status === 'PENDING' || s.status === 'IN_TRANSIT' || s.status === 'DELAYED' || s.status === 'CUSTOMS_HOLD';
        const holdable = s.status === 'PENDING' || s.status === 'IN_TRANSIT' || s.status === 'DELAYED';
        const onHold = s.status === 'CUSTOMS_HOLD';
        // was missing entirely — nothing anywhere moved a shipment along
        // its actual logistics lifecycle (PENDING -> IN_TRANSIT -> DELIVERED).
        // Customs actions (clear/hold) are a separate concern from "is it
        // physically moving/arrived", so this is coordinator-only, same as
        // creating a shipment in the first place.
        const canProgress = hasAnyRole('COORDINATOR');
        const canDepart = s.status === 'PENDING' || s.status === 'DELAYED';
        const canDeliver = s.status === 'IN_TRANSIT' || s.status === 'CUSTOMS_CLEARED';
        let actions = '';
        if (canProgress) {
            if (canDepart) actions += `<button class="action-btn" onclick="updateStatus(${s.id}, 'IN_TRANSIT')">Mark in transit</button> `;
            if (canDeliver) actions += `<button class="action-btn" onclick="updateStatus(${s.id}, 'DELIVERED')">Mark delivered</button> `;
        }
        if (canClearCustoms) {
            if (clearable) actions += `<button class="action-btn" onclick="updateStatus(${s.id}, 'CUSTOMS_CLEARED')">Clear customs</button> `;
            if (holdable) actions += `<button class="action-btn" onclick="holdShipment(${s.id})">Hold</button> `;
            if (onHold) actions += `<button class="action-btn" onclick="updateStatus(${s.id}, 'PENDING')">Release hold</button>`;
        }
        body.innerHTML += `<tr>
          <td class="ref">${s.id}</td>
          <td class="ref">${s.shipmentRef}</td>
          <td>${s.origin} &rarr; ${s.destination}</td>
          <td class="ref">${s.hsCode || '—'}</td>
          <td>${s.declaredValue ? '$' + s.declaredValue.toLocaleString() : '—'}</td>
          <td><span class="badge ${s.status}">${s.status}</span></td>
          <td>${actions}</td>
        </tr>`;
    });

    // feed the Place Order shipment picker — only PENDING shipments are
    // open to book onto, same rule the backend already enforces.
    const shipmentSelect = document.getElementById('orderShipmentId');
    if (shipmentSelect) {
        const current = shipmentSelect.value;
        const pending = shipments.filter(s => s.status === 'PENDING');
        shipmentSelect.innerHTML = '<option value="">Select a shipment…</option>' +
            pending.map(s => `<option value="${s.id}">${s.shipmentRef || '#' + s.id} — ${s.origin} → ${s.destination}</option>`).join('');
        if (current) shipmentSelect.value = current;
    }
}

async function holdShipment(id) {
    const reason = prompt('Reason for placing this shipment on customs hold:');
    if (reason === null) return; // cancelled
    if (!reason.trim()) { alert('A reason is required to place a hold'); return; }
    const res = await fetch(`api/shipments/${id}/status?status=CUSTOMS_HOLD&reason=${encodeURIComponent(reason.trim())}`, {
        method: 'PUT', headers: authHeaders()
    });
    if (!res.ok) { alert(await res.text() || 'Could not place hold'); return; }
    loadShipments();
    if (canSee('COORDINATOR')) loadAuditLog();
}

async function createShipment() {
    const ref = document.getElementById('ref').value;
    const origin = document.getElementById('origin').value;
    const destination = document.getElementById('destination').value;
    const hsCode = document.getElementById('hsCode').value;
    const declaredValue = document.getElementById('declaredValue').value;
    const deadlineInput = document.getElementById('customsDeadline').value;

    const valid = validateForm([
        { id: 'origin', value: origin, checks: [V.required('Origin is required')] },
        {
            id: 'destination', value: destination, checks: [
                V.required('Destination is required'),
                V.notEqualTo(() => origin, 'Destination must differ from origin')
            ]
        },
        { id: 'hsCode', value: hsCode, checks: [V.required('HS code is required')] },
        { id: 'declaredValue', value: declaredValue, checks: [V.positiveNumber('Declared value must be greater than 0')] }
    ]);
    if (!valid) return;

    const body = {
        shipmentRef: ref, origin, destination, hsCode,
        declaredValue: parseFloat(declaredValue) || 0,
        // was hardcoded to "always 5 days from now" with no way to
        // override it — meaning there was no way to create a shipment
        // whose deadline had already passed, which is a precondition the
        // delay scan requires. Now uses whatever the coordinator picks, and
        // only falls back to the 5-day default if the field is left blank.
        customsDeadline: (deadlineInput ? new Date(deadlineInput) : new Date(Date.now() + 5 * 86400000)).toISOString(),
        status: 'PENDING',
        vendor: document.getElementById('shipmentVendor').value ? { id: parseInt(document.getElementById('shipmentVendor').value) } : null
    };
    const res = await fetch('api/shipments', { method: 'POST', headers: authHeaders(), body: JSON.stringify(body) });
    if (!res.ok) { alert(await res.text() || 'Could not create shipment'); return; }
    ['ref', 'origin', 'destination', 'hsCode', 'declaredValue', 'customsDeadline'].forEach(id => document.getElementById(id).value = '');
    document.getElementById('shipmentVendor').value = '';
    loadShipments();
}

async function updateStatus(id, status) {
    const res = await fetch(`api/shipments/${id}/status?status=${status}`, { method: 'PUT', headers: authHeaders() });
    if (!res.ok) alert(await res.text());
    loadShipments();
    if (canSee('COORDINATOR,WAREHOUSE_MANAGER')) loadAlerts();
}

async function loadAlerts() {
    const res = await fetch('api/monitoring/alerts', { headers: authHeaders() });
    if (res.status === 401) return logout();
    const alerts = await res.json();
    const list = document.getElementById('alertsList');
    list.innerHTML = alerts.length
        ? alerts.map(a => `<div class="alert-item">
                <strong>${a.alertType}</strong><br>${a.message}
                <button class="btn-ghost" onclick="dismissAlert(${a.id})">Dismiss</button>
              </div>`).join('')
        : '<div class="alert-empty">No active alerts</div>';
}

async function dismissAlert(id) {
    const res = await fetch(`api/monitoring/alerts/${id}/resolve`, { method: 'POST', headers: authHeaders() });
    if (res.status === 401) return logout();
    if (!res.ok) { alert(await res.text() || 'Could not dismiss alert'); return; }
    loadAlerts();
}

async function loadVendors() {
    const res = await fetch('api/vendors', { headers: authHeaders() });
    if (res.status === 401) return logout();
    const vendors = await res.json();
    const list = document.getElementById('vendorsList');
    list.innerHTML = vendors.length
        ? vendors.map(v => `<div class="mini-row"><span class="ref">${v.name}</span><span class="mini-meta">${v.contactEmail || ''} &middot; ${v.performanceRating.toFixed(1)}&#9733;</span></div>`).join('')
        : '<div class="alert-empty">No vendors registered yet</div>';

    // feed the New Shipment vendor picker
    const vendorSelect = document.getElementById('shipmentVendor');
    if (vendorSelect) {
        const current = vendorSelect.value;
        vendorSelect.innerHTML = '<option value="">No vendor (assign later)</option>' +
            vendors.map(v => `<option value="${v.id}">${v.name}</option>`).join('');
        if (current) vendorSelect.value = current;
    }

    // feed the Add Inventory Item vendor picker (supplying vendor)
    const invVendorSelect = document.getElementById('invVendor');
    if (invVendorSelect) {
        const current = invVendorSelect.value;
        invVendorSelect.innerHTML = '<option value="">No vendor</option>' +
            vendors.map(v => `<option value="${v.id}">${v.name}</option>`).join('');
        if (current) invVendorSelect.value = current;
    }

    // feed the Team panel's vendor picker (for granting VENDOR_REP)
    window.__vendorsCache = vendors;
    document.querySelectorAll('.team-vendor-select').forEach(sel => {
        const current = sel.value;
        sel.innerHTML = '<option value="">Select vendor…</option>' +
            vendors.map(v => `<option value="${v.id}">${v.name}</option>`).join('');
        if (current) sel.value = current;
    });
}

async function addVendor() {
    const name = document.getElementById('vendorName').value;
    const email = document.getElementById('vendorEmail').value;

    const valid = validateForm([
        { id: 'vendorName', value: name, checks: [V.required('Vendor name is required')] },
        { id: 'vendorEmail', value: email, checks: email ? [V.email('Enter a valid email address')] : [] }
    ]);
    if (!valid) return;

    const body = { name, contactEmail: email, performanceRating: 0 };
    const res = await fetch('api/vendors', { method: 'POST', headers: authHeaders(), body: JSON.stringify(body) });
    if (!res.ok) { alert(await res.text() || 'Could not register vendor'); return; }
    document.getElementById('vendorName').value = '';
    document.getElementById('vendorEmail').value = '';
    loadVendors();
}

async function loadInventory() {
    const res = await fetch('api/inventory', { headers: authHeaders() });
    if (res.status === 401) return logout();
    const items = await res.json();
    const body = document.getElementById('inventoryBody');
    body.innerHTML = items.length
        ? ''
        : '<tr><td colspan="7" class="alert-empty">No items yet</td></tr>';
    items.forEach(i => {
        const low = i.quantityOnHand < i.reorderLevel;
        body.innerHTML += `<tr>
          <td class="ref">${i.sku}</td>
          <td>${i.name}</td>
          <td>${low ? '<span class="badge DELAYED">' + i.quantityOnHand + '</span>' : i.quantityOnHand}</td>
          <td>${i.reorderLevel}</td>
          <td>${i.unitPrice ? '$' + i.unitPrice.toLocaleString() : '$0 — click Edit price'}</td>
          <td>${i.vendor ? i.vendor.name : '—'}</td>
          <td>
            <button class="action-btn" onclick="adjustInventory('${i.sku}', 10)">+10</button>
            <button class="action-btn" onclick="adjustInventory('${i.sku}', -10)">-10</button>
            <button class="action-btn" onclick="editPrice('${i.sku}', ${i.unitPrice || 0})">Edit price</button>
          </td>
        </tr>`;
    });
}

async function addInventoryItem() {
    const sku = document.getElementById('invSku').value;
    const name = document.getElementById('invName').value;
    const qty = document.getElementById('invQty').value;
    const reorder = document.getElementById('invReorder').value;
    const price = document.getElementById('invPrice').value;
    const vendorId = document.getElementById('invVendor').value;

    const valid = validateForm([
        { id: 'invSku', value: sku, checks: [V.required('SKU is required')] },
        { id: 'invName', value: name, checks: [V.required('Item name is required')] },
        { id: 'invQty', value: qty, checks: [V.nonNegativeNumber('Starting quantity cannot be negative')] },
        { id: 'invReorder', value: reorder, checks: [V.nonNegativeNumber('Reorder level cannot be negative')] },
        { id: 'invPrice', value: price, checks: price ? [V.nonNegativeNumber('Unit price cannot be negative')] : [] }
    ]);
    if (!valid) return;

    const body = {
        sku, name, quantityOnHand: parseInt(qty) || 0, reorderLevel: parseInt(reorder) || 0,
        unitPrice: parseFloat(price) || 0,
        vendor: vendorId ? { id: parseInt(vendorId) } : null
    };
    const res = await fetch('api/inventory', { method: 'POST', headers: authHeaders(), body: JSON.stringify(body) });
    if (!res.ok) { alert(await res.text() || 'Could not add item'); return; }
    ['invSku', 'invName', 'invQty', 'invReorder', 'invPrice'].forEach(id => document.getElementById(id).value = '');
    document.getElementById('invVendor').value = '';
    loadInventory();
    if (canSee('COORDINATOR,WAREHOUSE_MANAGER,CUSTOMER')) loadProductCatalog();
}

async function adjustInventory(sku, delta) {
    const res = await fetch(`api/inventory/${sku}/adjust?delta=${delta}`, { method: 'PUT', headers: authHeaders() });
    if (!res.ok) alert(await res.text());
    loadInventory();
    if (canSee('COORDINATOR,WAREHOUSE_MANAGER,CUSTOMER')) loadProductCatalog();
}

async function editPrice(sku, currentPrice) {
    const input = prompt(`New unit price for ${sku} ($):`, currentPrice);
    if (input === null) return; // cancelled
    const value = parseFloat(input);
    if (isNaN(value) || value < 0) { alert('Enter a valid, non-negative price'); return; }
    const res = await fetch(`api/inventory/${sku}/price?unitPrice=${value}`, { method: 'PUT', headers: authHeaders() });
    if (!res.ok) { alert(await res.text() || 'Could not update price'); return; }
    loadInventory();
    if (canSee('COORDINATOR,WAREHOUSE_MANAGER,CUSTOMER')) loadProductCatalog();
}

// Customer-safe product picker for the Place Order form — sku + name +
// in-stock only, no internal quantities/reorder levels (see
// InventoryResource.catalog()).
async function loadProductCatalog() {
    const res = await fetch('api/inventory/catalog', { headers: authHeaders() });
    if (res.status === 401) return logout();
    if (!res.ok) return;
    const items = await res.json();
    const select = document.getElementById('orderSku');
    if (!select) return;
    const current = select.value;
    select.innerHTML = '<option value="">Select a product…</option>' +
        items.map(i => `<option value="${i.sku}" ${!i.inStock ? 'disabled' : ''}>${i.name} (${i.sku}) — $${(i.unitPrice || 0).toLocaleString()}${i.inStock ? '' : ' — out of stock'}</option>`).join('');
    if (current) select.value = current;
}

async function loadOrders() {
    const res = await fetch('api/orders', { headers: authHeaders() });
    if (res.status === 401) return logout();
    const orders = await res.json();
    const body = document.getElementById('ordersBody');
    body.innerHTML = orders.length
        ? ''
        : '<tr><td colspan="5" class="alert-empty">No orders yet</td></tr>';
    orders.forEach(o => {
        body.innerHTML += `<tr>
          <td class="ref">${o.orderRef || '(unset)'}</td>
          <td>${o.shipment ? o.shipment.shipmentRef : '—'}</td>
          <td>${o.quantity}</td>
          <td>${o.totalPrice ? '$' + o.totalPrice.toLocaleString() : '—'}</td>
          <td><span class="badge PENDING">${o.status}</span></td>
        </tr>`;
    });
}

async function placeOrder() {
    const shipmentIdRaw = document.getElementById('orderShipmentId').value;
    const sku = document.getElementById('orderSku').value;
    const qty = document.getElementById('orderQty').value;

    const valid = validateForm([
        { id: 'orderShipmentId', value: shipmentIdRaw, checks: [V.required('Select a shipment')] },
        { id: 'orderSku', value: sku, checks: [V.required('Select a product')] },
        { id: 'orderQty', value: qty, checks: [V.positiveNumber('Quantity must be greater than 0')] }
    ]);
    if (!valid) return;

    const body = {
        order: { shipment: { id: parseInt(shipmentIdRaw) } }, // orderRef omitted — server generates one
        sku,
        quantity: parseInt(qty) || 0
    };
    const res = await fetch('api/orders', { method: 'POST', headers: authHeaders(), body: JSON.stringify(body) });
    if (!res.ok) { alert(await res.text() || 'Could not place order'); return; }
    const placed = await res.json();
    ['orderShipmentId', 'orderSku', 'orderQty'].forEach(id => document.getElementById(id).value = '');
    alert(`Order placed: ${placed.orderRef} — total $${(placed.totalPrice || 0).toLocaleString()}`);
    loadOrders();
    if (canSee('COORDINATOR,WAREHOUSE_MANAGER')) loadInventory();
    if (canSee('COORDINATOR,WAREHOUSE_MANAGER,CUSTOMER')) loadProductCatalog();
    loadShipments(); // a PENDING shipment may now be "yours" — refresh the list
}

async function loadAuditLog() {
    const res = await fetch('api/audit-log?limit=30', { headers: authHeaders() });
    if (res.status === 401) return logout();
    const entries = await res.json();
    const list = document.getElementById('auditList');
    list.innerHTML = entries.length
        ? entries.map(e => `<div class="audit-row">
            <span class="audit-action">${e.action}</span>
            <span class="audit-entity">${e.entityType}${e.entityId ? ' #' + e.entityId : ''}</span>
            <span class="audit-time">${new Date(e.occurredAt).toLocaleString()}</span>
            ${e.details ? '<div class="audit-details">' + e.details + '</div>' : ''}
          </div>`).join('')
        : '<div class="alert-empty">No audit entries yet</div>';
}

const GRANTABLE_ROLES = ['CUSTOMER', 'CUSTOMS_AGENT', 'WAREHOUSE_MANAGER', 'VENDOR_REP'];

function roleLabel(role) {
    return ({
        CUSTOMER: 'Customer',
        CUSTOMS_AGENT: 'Customs Agent',
        WAREHOUSE_MANAGER: 'Warehouse Manager',
        VENDOR_REP: 'Vendor Rep'
    })[role] || role;
}

async function loadTeam() {
    const res = await fetch('api/users', { headers: authHeaders() });
    if (res.status === 401) return logout();
    const users = await res.json();
    const list = document.getElementById('teamList');
    list.innerHTML = users.length ? '' : '<div class="alert-empty">No users yet</div>';
    const vendors = window.__vendorsCache || [];
    users.forEach(u => {
        const currentRole = (u.roles && u.roles[0]) || 'CUSTOMER';
        const options = GRANTABLE_ROLES.map(r =>
            `<option value="${r}" ${r === currentRole ? 'selected' : ''}>${roleLabel(r)}</option>`
        ).join('');
        const vendorOptions = '<option value="">Select vendor…</option>' +
            vendors.map(v => `<option value="${v.id}" ${u.vendor && u.vendor.id === v.id ? 'selected' : ''}>${v.name}</option>`).join('');
        list.innerHTML += `<div class="team-row">
            <div>
                <div class="ref">${u.name || u.email}</div>
                <div class="mini-meta">${u.email}</div>
            </div>
            <select id="role-${u.id}" onchange="toggleTeamVendorSelect(${u.id})">${options}</select>
            <select id="vendor-${u.id}" class="team-vendor-select" style="display:${currentRole === 'VENDOR_REP' ? 'inline-block' : 'none'}">${vendorOptions}</select>
            <button class="action-btn" onclick="assignRole(${u.id})">Save</button>
        </div>`;
    });
}

function toggleTeamVendorSelect(userId) {
    const role = document.getElementById(`role-${userId}`).value;
    const vendorSelect = document.getElementById(`vendor-${userId}`);
    if (vendorSelect) vendorSelect.style.display = (role === 'VENDOR_REP') ? 'inline-block' : 'none';
}

async function assignRole(userId) {
    const role = document.getElementById(`role-${userId}`).value;
    const vendorSelect = document.getElementById(`vendor-${userId}`);
    const vendorId = (role === 'VENDOR_REP' && vendorSelect && vendorSelect.value) ? parseInt(vendorSelect.value) : null;
    if (role === 'VENDOR_REP' && !vendorId) {
        alert('Select which vendor company this person represents');
        return;
    }
    const res = await fetch(`api/users/${userId}/roles`, {
        method: 'PUT',
        headers: authHeaders(),
        body: JSON.stringify({ roles: [role], vendorId })
    });
    if (!res.ok) { alert(await res.text() || 'Could not update role'); return; }
    loadTeam();
}

async function runTimer(name, btn) {
    const original = btn.textContent;
    btn.disabled = true;
    btn.textContent = 'Running…';
    try {
        const res = await fetch(`api/admin/timers/${name}`, { method: 'POST', headers: authHeaders() });
        if (!res.ok) { alert(await res.text() || 'Timer run failed'); return; }
        loadAlerts();
        loadAuditLog();
        loadVendors();
        loadShipments();
    } finally {
        btn.disabled = false;
        btn.textContent = original;
    }
}

applyRoleVisibility();

loadShipments();
if (canSee('COORDINATOR,WAREHOUSE_MANAGER,CUSTOMS_AGENT,CUSTOMER')) loadOrders();
if (canSee('COORDINATOR,WAREHOUSE_MANAGER')) loadInventory();
if (canSee('COORDINATOR,WAREHOUSE_MANAGER,CUSTOMER')) loadProductCatalog();
if (canSee('COORDINATOR,WAREHOUSE_MANAGER')) loadAlerts();
if (canSee('COORDINATOR,WAREHOUSE_MANAGER')) loadVendors();
if (canSee('COORDINATOR')) loadTeam();
if (canSee('COORDINATOR')) loadAuditLog();