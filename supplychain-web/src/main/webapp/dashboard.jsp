<%--
  Created by IntelliJ IDEA.
  User: hussa
  Date: 8/21/2026
  Time: 9:21 PM
  To change this template use File | Settings | File Templates.
--%>
<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <title>Global Supply Chain | Dashboard</title>
    <style>
        * { box-sizing: border-box; }
        body { font-family: 'Segoe UI', Arial, sans-serif; background: #f1f5f9; margin: 0; color: #1e293b; }
        header { background: #0f172a; color: white; padding: 16px 32px; display: flex; justify-content: space-between; align-items: center; }
        header h1 { font-size: 18px; margin: 0; }
        header button { background: #334155; color: white; border: none; padding: 8px 16px; border-radius: 6px; cursor: pointer; }
        main { max-width: 1100px; margin: 24px auto; padding: 0 20px; display: grid; grid-template-columns: 2fr 1fr; gap: 24px; }
        .panel { background: white; border-radius: 10px; padding: 20px; box-shadow: 0 1px 3px rgba(0,0,0,0.08); margin-bottom: 24px; }
        .panel h2 { font-size: 16px; margin: 0 0 16px; display: flex; justify-content: space-between; align-items: center; }
        .panel h2 button { font-size: 12px; padding: 6px 12px; background: #e2e8f0; border: none; border-radius: 6px; cursor: pointer; }
        table { width: 100%; border-collapse: collapse; font-size: 13px; }
        th { text-align: left; color: #64748b; font-weight: 600; padding: 8px; border-bottom: 2px solid #e2e8f0; }
        td { padding: 8px; border-bottom: 1px solid #f1f5f9; }
        .badge { padding: 3px 10px; border-radius: 20px; font-size: 11px; font-weight: 600; }
        .badge.PENDING { background: #fef3c7; color: #92400e; }
        .badge.IN_TRANSIT { background: #dbeafe; color: #1e40af; }
        .badge.DELAYED { background: #fee2e2; color: #991b1b; }
        .badge.CUSTOMS_CLEARED { background: #d1fae5; color: #065f46; }
        .badge.DELIVERED { background: #e0e7ff; color: #3730a3; }
        .action-btn { background: #3b82f6; color: white; border: none; padding: 5px 10px; border-radius: 5px; font-size: 12px; cursor: pointer; }
        .form-row { display: flex; flex-direction: column; gap: 10px; }
        .form-row input { padding: 9px; border: 1px solid #cbd5e1; border-radius: 6px; font-size: 13px; }
        .form-row button { padding: 10px; background: #0f172a; color: white; border: none; border-radius: 6px; cursor: pointer; font-weight: 600; }
        .alert-item { padding: 10px; border-left: 3px solid #f59e0b; background: #fffbeb; margin-bottom: 8px; border-radius: 4px; font-size: 13px; }
        .alert-empty { color: #94a3b8; font-size: 13px; }
    </style>
</head>
<body>
<header>
    <h1>🚚 Global Supply Chain — Logistics Console</h1>
    <button onclick="logout()">Logout</button>
</header>

<main>
    <div>
        <div class="panel">
            <h2>Shipments <button onclick="loadShipments()">Refresh</button></h2>
            <table>
                <thead><tr><th>Ref</th><th>Route</th><th>Status</th><th>Action</th></tr></thead>
                <tbody id="shipmentsBody"></tbody>
            </table>
        </div>

        <div class="panel">
            <h2>Create Shipment</h2>
            <div class="form-row">
                <input id="ref" placeholder="Shipment Ref (e.g. SHIP-1001)">
                <input id="origin" placeholder="Origin">
                <input id="destination" placeholder="Destination">
                <input id="hsCode" placeholder="HS Code (e.g. 8471.30)">
                <input id="declaredValue" placeholder="Declared Value ($)" type="number">
                <button onclick="createShipment()">Create Shipment</button>
            </div>
        </div>
    </div>

    <div>
        <div class="panel">
            <h2>Unresolved Alerts <button onclick="loadAlerts()">Refresh</button></h2>
            <div id="alertsList"></div>
        </div>
    </div>
</main>

<script>
    const token = sessionStorage.getItem('token');
    if (!token) window.location.href = 'login.jsp';

    function authHeaders() {
        return {'Authorization': 'Bearer ' + token, 'Content-Type': 'application/json'};
    }
    function logout() {
        sessionStorage.removeItem('token');
        window.location.href = 'login.jsp';
    }

    async function loadShipments() {
        const res = await fetch('/supplychain/api/shipments', {headers: authHeaders()});
        const shipments = await res.json();
        const body = document.getElementById('shipmentsBody');
        body.innerHTML = shipments.length ? '' : '<tr><td colspan="4" style="color:#94a3b8">No shipments yet</td></tr>';
        shipments.forEach(s => {
            body.innerHTML += `<tr>
          <td><strong>${s.shipmentRef}</strong></td>
          <td>${s.origin} → ${s.destination}</td>
          <td><span class="badge ${s.status}">${s.status}</span></td>
          <td><button class="action-btn" onclick="updateStatus(${s.id}, 'CUSTOMS_CLEARED')">Clear Customs</button></td>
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
        await fetch('/supplychain/api/shipments', { method: 'POST', headers: authHeaders(), body: JSON.stringify(body) });
        ['ref','origin','destination','hsCode','declaredValue'].forEach(id => document.getElementById(id).value = '');
        loadShipments();
    }

    async function updateStatus(id, status) {
        const res = await fetch(`/supplychain/api/shipments/${id}/status?status=${status}`, { method: 'PUT', headers: authHeaders() });
        if (!res.ok) alert(await res.text());
        loadShipments();
        loadAlerts();
    }

    async function loadAlerts() {
        const res = await fetch('/supplychain/api/monitoring/alerts', {headers: authHeaders()});
        const alerts = await res.json();
        const list = document.getElementById('alertsList');
        list.innerHTML = alerts.length
            ? alerts.map(a => `<div class="alert-item"><strong>${a.alertType}</strong><br>${a.message}</div>`).join('')
            : '<div class="alert-empty">No active alerts</div>';
    }

    loadShipments();
    loadAlerts();
</script>
</body>
</html>
