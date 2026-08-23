const token = sessionStorage.getItem('token');
if (!token) window.location.href = 'login.jsp';

// --- decode roles straight out of the JWT payload (base64url, no library needed) ---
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

// Hide anything the current role can't use, and label the header with the role.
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
    // visible to every authenticated role — no gate needed
    const res = await fetch('api/shipments', { headers: authHeaders() });
    if (res.status === 401) return logout();
    const body = document.getElementById('shipmentsBody');
    const canClearCustoms = hasAnyRole('COORDINATOR,CUSTOMS_AGENT');
    const shipments = await res.json();
    body.innerHTML = shipments.length
        ? ''
        : '<tr><td colspan="5" class="alert-empty">No shipments logged yet</td></tr>';
    shipments.forEach(s => {
        body.innerHTML += `<tr>
          <td class="ref">${s.id}</td>
          <td class="ref">${s.shipmentRef}</td>
          <td>${s.origin} &rarr; ${s.destination}</td>
          <td><span class="badge ${s.status}">${s.status}</span></td>
          <td>${canClearCustoms ? `<button class="action-btn" onclick="updateStatus(${s.id}, 'CUSTOMS_CLEARED')">Clear customs</button>` : ''}</td>
        </tr>`;
    });
}

async function createShipment() {
    const body = {
        shipmentRef: document.getElementById('ref').value,
        origin: document.getElementById('origin').value,
        destination: document.getElementById('destination').value,
        hsCode: document.getElementById('hsCode').value,
        declaredValue: parseFloat(document.getElementById('declaredValue').value) || 0,
        customsDeadline: new Date(Date.now() + 5 * 86400000).toISOString(),
        status: 'PENDING'
    };
    const res = await fetch('api/shipments', { method: 'POST', headers: authHeaders(), body: JSON.stringify(body) });
    if (!res.ok) { alert(await res.text() || 'Could not create shipment'); return; }
    ['ref', 'origin', 'destination', 'hsCode', 'declaredValue'].forEach(id => document.getElementById(id).value = '');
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
        ? alerts.map(a => `<div class="alert-item"><strong>${a.alertType}</strong><br>${a.message}</div>`).join('')
        : '<div class="alert-empty">No active alerts</div>';
}

async function loadVendors() {
    const res = await fetch('api/vendors', { headers: authHeaders() });
    if (res.status === 401) return logout();
    const vendors = await res.json();
    const list = document.getElementById('vendorsList');
    list.innerHTML = vendors.length
        ? vendors.map(v => `<div class="mini-row"><span class="ref">${v.name}</span><span class="mini-meta">${v.contactEmail || ''} &middot; ${v.performanceRating.toFixed(1)}&#9733;</span></div>`).join('')
        : '<div class="alert-empty">No vendors registered yet</div>';
}

async function addVendor() {
    const body = {
        name: document.getElementById('vendorName').value,
        contactEmail: document.getElementById('vendorEmail').value,
        performanceRating: 0
    };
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
        : '<tr><td colspan="5" class="alert-empty">No items yet</td></tr>';
    items.forEach(i => {
        const low = i.quantityOnHand < i.reorderLevel;
        body.innerHTML += `<tr>
          <td class="ref">${i.sku}</td>
          <td>${i.name}</td>
          <td>${low ? '<span class="badge DELAYED">' + i.quantityOnHand + '</span>' : i.quantityOnHand}</td>
          <td>${i.reorderLevel}</td>
          <td>
            <button class="action-btn" onclick="adjustInventory('${i.sku}', 10)">+10</button>
            <button class="action-btn" onclick="adjustInventory('${i.sku}', -10)">-10</button>
          </td>
        </tr>`;
    });
}

async function addInventoryItem() {
    const body = {
        sku: document.getElementById('invSku').value,
        name: document.getElementById('invName').value,
        quantityOnHand: parseInt(document.getElementById('invQty').value) || 0,
        reorderLevel: parseInt(document.getElementById('invReorder').value) || 0
    };
    const res = await fetch('api/inventory', { method: 'POST', headers: authHeaders(), body: JSON.stringify(body) });
    if (!res.ok) { alert(await res.text() || 'Could not add item'); return; }
    ['invSku', 'invName', 'invQty', 'invReorder'].forEach(id => document.getElementById(id).value = '');
    loadInventory();
}

async function adjustInventory(sku, delta) {
    const res = await fetch(`api/inventory/${sku}/adjust?delta=${delta}`, { method: 'PUT', headers: authHeaders() });
    if (!res.ok) alert(await res.text());
    loadInventory();
}

async function loadOrders() {
    const res = await fetch('api/orders', { headers: authHeaders() });
    if (res.status === 401) return logout();
    const orders = await res.json();
    const body = document.getElementById('ordersBody');
    body.innerHTML = orders.length
        ? ''
        : '<tr><td colspan="4" class="alert-empty">No orders yet</td></tr>';
    orders.forEach(o => {
        body.innerHTML += `<tr>
          <td class="ref">${o.orderRef || '(unset)'}</td>
          <td>${o.shipment ? o.shipment.shipmentRef : '—'}</td>
          <td>${o.quantity}</td>
          <td><span class="badge PENDING">${o.status}</span></td>
        </tr>`;
    });
}

async function placeOrder() {
    const shipmentId = parseInt(document.getElementById('orderShipmentId').value);
    const body = {
        order: {
            orderRef: document.getElementById('orderRef').value,
            shipment: { id: shipmentId }
        },
        sku: document.getElementById('orderSku').value,
        quantity: parseInt(document.getElementById('orderQty').value) || 0
    };
    const res = await fetch('api/orders', { method: 'POST', headers: authHeaders(), body: JSON.stringify(body) });
    if (!res.ok) { alert(await res.text() || 'Could not place order'); return; }
    ['orderRef', 'orderShipmentId', 'orderSku', 'orderQty'].forEach(id => document.getElementById(id).value = '');
    loadOrders();
    loadInventory();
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
    users.forEach(u => {
        const currentRole = (u.roles && u.roles[0]) || 'CUSTOMER';
        const options = GRANTABLE_ROLES.map(r =>
            `<option value="${r}" ${r === currentRole ? 'selected' : ''}>${roleLabel(r)}</option>`
        ).join('');
        list.innerHTML += `<div class="team-row">
            <div>
                <div class="ref">${u.name || u.email}</div>
                <div class="mini-meta">${u.email}</div>
            </div>
            <select id="role-${u.id}">${options}</select>
            <button class="action-btn" onclick="assignRole(${u.id})">Save</button>
        </div>`;
    });
}

async function assignRole(userId) {
    const role = document.getElementById(`role-${userId}`).value;
    const res = await fetch(`api/users/${userId}/roles`, {
        method: 'PUT',
        headers: authHeaders(),
        body: JSON.stringify({ roles: [role] })
    });
    if (!res.ok) { alert(await res.text() || 'Could not update role'); return; }
    loadTeam();
}

// --- boot: hide what this role can't use, then only fetch what's left visible ---
applyRoleVisibility();

loadShipments(); // always visible
if (canSee('COORDINATOR,WAREHOUSE_MANAGER,CUSTOMS_AGENT')) loadOrders();
if (canSee('COORDINATOR,WAREHOUSE_MANAGER')) loadInventory();
if (canSee('COORDINATOR,WAREHOUSE_MANAGER')) loadAlerts();
if (canSee('COORDINATOR,WAREHOUSE_MANAGER')) loadVendors();
if (canSee('COORDINATOR')) loadTeam();
if (canSee('COORDINATOR')) loadAuditLog();