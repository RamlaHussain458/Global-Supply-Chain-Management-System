const token = sessionStorage.getItem('token');
if (!token) window.location.href = 'login.jsp';

const GRANTABLE_ROLES = ['CUSTOMER', 'CUSTOMS_AGENT', 'WAREHOUSE_MANAGER', 'VENDOR_REP'];

function authHeaders() {
    return { 'Authorization': 'Bearer ' + token, 'Content-Type': 'application/json' };
}

function logout() {
    sessionStorage.removeItem('token');
    window.location.href = 'login.jsp';
}

// Renders a "restricted" placeholder instead of crashing when a role can't
// see a given panel (e.g. Audit Log / Team are COORDINATOR-only).
function restrictedNote(el) {
    el.innerHTML = '<div class="alert-empty">Restricted to your role — nothing to show here.</div>';
}

async function loadShipments() {
    const res = await fetch('api/shipments', { headers: authHeaders() });
    if (res.status === 401) return logout();
    const body = document.getElementById('shipmentsBody');
    if (res.status === 403) { body.innerHTML = '<tr><td colspan="5" class="alert-empty">Restricted to your role</td></tr>'; return; }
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
          <td><button class="action-btn" onclick="updateStatus(${s.id}, 'CUSTOMS_CLEARED')">Clear customs</button></td>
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
    loadAlerts();
}

async function loadAlerts() {
    const res = await fetch('api/monitoring/alerts', { headers: authHeaders() });
    if (res.status === 401) return logout();
    const list = document.getElementById('alertsList');
    if (res.status === 403) return restrictedNote(list);
    const alerts = await res.json();
    list.innerHTML = alerts.length
        ? alerts.map(a => `<div class="alert-item"><strong>${a.alertType}</strong><br>${a.message}</div>`).join('')
        : '<div class="alert-empty">No active alerts</div>';
}

async function loadVendors() {
    const res = await fetch('api/vendors', { headers: authHeaders() });
    if (res.status === 401) return logout();
    const list = document.getElementById('vendorsList');
    if (res.status === 403) return restrictedNote(list);
    const vendors = await res.json();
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
    if (res.status === 403) { alert('Only a coordinator can register vendors.'); return; }
    if (!res.ok) { alert(await res.text() || 'Could not register vendor'); return; }
    document.getElementById('vendorName').value = '';
    document.getElementById('vendorEmail').value = '';
    loadVendors();
}

async function loadInventory() {
    const res = await fetch('api/inventory', { headers: authHeaders() });
    if (res.status === 401) return logout();
    const body = document.getElementById('inventoryBody');
    if (res.status === 403) { body.innerHTML = '<tr><td colspan="5" class="alert-empty">Restricted to your role</td></tr>'; return; }
    const items = await res.json();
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
    const body = document.getElementById('ordersBody');
    if (res.status === 403) { body.innerHTML = '<tr><td colspan="4" class="alert-empty">Restricted to your role</td></tr>'; return; }
    const orders = await res.json();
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
    if (!res.ok) {
        alert(await res.text() || 'Could not place order');
        return;
    }
    ['orderRef', 'orderShipmentId', 'orderSku', 'orderQty'].forEach(id => document.getElementById(id).value = '');
    loadOrders();
    loadInventory();
}

async function loadAuditLog() {
    const res = await fetch('api/audit-log?limit=30', { headers: authHeaders() });
    if (res.status === 401) return logout();
    const list = document.getElementById('auditList');
    if (res.status === 403) return restrictedNote(list);
    const entries = await res.json();
    list.innerHTML = entries.length
        ? entries.map(e => `<div class="audit-row">
            <span class="audit-action">${e.action}</span>
            <span class="audit-entity">${e.entityType}${e.entityId ? ' #' + e.entityId : ''}</span>
            <span class="audit-time">${new Date(e.occurredAt).toLocaleString()}</span>
            ${e.details ? '<div class="audit-details">' + e.details + '</div>' : ''}
          </div>`).join('')
        : '<div class="alert-empty">No audit entries yet</div>';
}

async function loadTeam() {
    const res = await fetch('api/users', { headers: authHeaders() });
    if (res.status === 401) return logout();
    const list = document.getElementById('teamList');
    if (res.status === 403) return restrictedNote(list);
    const users = await res.json();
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

function roleLabel(role) {
    return ({
        CUSTOMER: 'Customer',
        CUSTOMS_AGENT: 'Customs Agent',
        WAREHOUSE_MANAGER: 'Warehouse Manager',
        VENDOR_REP: 'Vendor Rep'
    })[role] || role;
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

loadShipments();
loadAlerts();
loadVendors();
loadInventory();
loadOrders();
loadAuditLog();
loadTeam();