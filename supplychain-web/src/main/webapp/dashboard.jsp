<%--
  Created by IntelliJ IDEA.
  User: hussa
  Date: 8/21/2026
  Time: 9:21 PM
  To change this template use File | Settings | File Templates.
--%>

<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Global Supply Chain — Console</title>
    <link rel="stylesheet" href="assets/css/app.css">
</head>
<body>
<header class="console-header">
    <div class="header-title">
        <svg class="crest crest-header" viewBox="0 0 48 48" xmlns="http://www.w3.org/2000/svg" aria-hidden="true">
            <circle cx="24" cy="24" r="21" fill="none" stroke="currentColor" stroke-width="1.4"/>
            <path d="M24 8 L24 40 M8 24 L40 24" stroke="currentColor" stroke-width="1" opacity="0.5"/>
            <path d="M13 30 L24 15 L35 30 Z" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linejoin="round"/>
            <circle cx="24" cy="24" r="2.4" fill="currentColor"/>
        </svg>
        <div>
            <h1>Global Supply Chain</h1>
            <div class="route" id="roleLine">LOGISTICS CONSOLE // GLOBALTRADE-LK</div>
        </div>
    </div>
    <button class="btn-logout" onclick="logout()">Sign Out</button>
</header>

<main class="console-main">
    <div>
        <div class="panel">
            <h2>Shipments <button class="btn-ghost" onclick="loadShipments()">Refresh</button></h2>
            <table>
                <thead><tr><th>ID</th><th>Ref</th><th>Route</th><th>HS Code</th><th title="Customs valuation of the whole shipment's cargo, for duty assessment — not any one order's price">Customs Value</th><th>Status</th><th>Action</th></tr></thead>
                <tbody id="shipmentsBody"></tbody>
            </table>
        </div>

        <div class="panel" data-roles="COORDINATOR">
            <h2>New Shipment</h2>
            <div class="form-row">
                <input id="ref" placeholder="Shipment ref (optional — auto-generated if blank)">
                <input id="origin" placeholder="Origin">
                <input id="destination" placeholder="Destination">
                <input id="hsCode" placeholder="HS code (e.g. 8471.30)" list="hsCodeSuggestions">
                <datalist id="hsCodeSuggestions">
                    <option value="8471.30">8471.30 — Portable computers</option>
                    <option value="8517.12">8517.12 — Mobile phones</option>
                    <option value="8517.62">8517.62 — Networking equipment</option>
                    <option value="8528.72">8528.72 — Televisions/monitors</option>
                    <option value="9403.60">9403.60 — Wooden furniture</option>
                    <option value="6109.10">6109.10 — Cotton garments</option>
                    <option value="3004.90">3004.90 — Pharmaceuticals</option>
                    <option value="8471.60">8471.60 — Computer peripherals</option>
                    <option value="7308.90">7308.90 — Structural metal fittings</option>
                    <option value="8544.42">8544.42 — Electrical cabling</option>
                </datalist>
                <input id="declaredValue" placeholder="Customs declared value for whole shipment ($)" type="number">
                <input id="customsDeadline" type="datetime-local" title="Customs deadline — defaults to 5 days from now if left blank. Set this in the past to test the delay scan without waiting.">
                <select id="shipmentVendor">
                    <option value="">No vendor (assign later)</option>
                </select>
                <button class="btn-primary" onclick="createShipment()">Create Shipment</button>
            </div>
        </div>

        <div class="panel" data-roles="COORDINATOR,WAREHOUSE_MANAGER,CUSTOMS_AGENT,CUSTOMER">
            <h2>Orders <button class="btn-ghost" onclick="loadOrders()">Refresh</button></h2>
            <table>
                <thead><tr><th>Ref</th><th>Shipment</th><th>Qty</th><th>Total</th><th>Status</th></tr></thead>
                <tbody id="ordersBody"></tbody>
            </table>
        </div>

        <div class="panel" data-roles="COORDINATOR,CUSTOMER">
            <h2>Place Order</h2>
            <p class="hint-line">Pick an open shipment and a product — the order ref is generated automatically.</p>
            <div class="form-row">
                <select id="orderShipmentId">
                    <option value="">Select a shipment…</option>
                </select>
                <select id="orderSku">
                    <option value="">Select a product…</option>
                </select>
                <input id="orderQty" placeholder="Quantity" type="number">
                <button class="btn-primary" onclick="placeOrder()">Place Order</button>
            </div>
        </div>

        <div class="panel" data-roles="COORDINATOR,WAREHOUSE_MANAGER">
            <h2>Inventory <button class="btn-ghost" onclick="loadInventory()">Refresh</button></h2>
            <table>
                <thead><tr><th>SKU</th><th>Name</th><th>On Hand</th><th>Reorder At</th><th>Price</th><th>Vendor</th><th>Adjust</th></tr></thead>
                <tbody id="inventoryBody"></tbody>
            </table>
            <div class="form-row" style="margin-top:14px">
                <input id="invSku" placeholder="SKU">
                <input id="invName" placeholder="Item name">
                <input id="invQty" placeholder="Starting quantity" type="number">
                <input id="invReorder" placeholder="Reorder level" type="number">
                <input id="invPrice" placeholder="Unit price ($)" type="number">
                <select id="invVendor">
                    <option value="">No vendor</option>
                </select>
                <button class="btn-primary" onclick="addInventoryItem()">Add Item</button>
            </div>
        </div>
    </div>

    <div>
        <div class="panel" data-roles="COORDINATOR,WAREHOUSE_MANAGER">
            <h2>Unresolved Alerts <button class="btn-ghost" onclick="loadAlerts()">Refresh</button></h2>
            <div id="alertsList"></div>
        </div>

        <div class="panel" data-roles="COORDINATOR">
            <h2>Team <button class="btn-ghost" onclick="loadTeam()">Refresh</button></h2>
            <p class="hint-line">Grants a person's role in the system. Pick a vendor company too when granting Vendor Rep.</p>
            <div id="teamList"></div>
        </div>

        <div class="panel" data-roles="COORDINATOR,WAREHOUSE_MANAGER">
            <h2>Vendors <button class="btn-ghost" onclick="loadVendors()">Refresh</button></h2>
            <div id="vendorsList"></div>
            <div class="form-row" style="margin-top:12px" data-roles="COORDINATOR">
                <input id="vendorName" placeholder="Vendor name">
                <input id="vendorEmail" placeholder="Contact email">
                <button class="btn-primary" onclick="addVendor()">Register Vendor</button>
            </div>
        </div>

        <div class="panel" data-roles="COORDINATOR">
            <h2>Timers</h2>
            <p class="hint-line">Runs the scan/recalc immediately instead of waiting for its real schedule — useful for testing and demos.</p>
            <div class="form-row">
                <button class="action-btn" onclick="runTimer('inventory-scan', this)">Run inventory low-stock scan</button>
                <button class="action-btn" onclick="runTimer('shipment-delay-scan', this)">Run shipment delay scan</button>
                <button class="action-btn" onclick="runTimer('vendor-performance', this)">Run vendor performance recalc</button>
            </div>
        </div>

        <div class="panel" data-roles="COORDINATOR">
            <h2>Audit Log <button class="btn-ghost" onclick="loadAuditLog()">Refresh</button></h2>
            <div id="auditList" class="audit-list"></div>
        </div>
    </div>
</main>

<script src="assets/js/validation.js"></script>
<script src="assets/js/dashboard.js"></script>
</body>
</html>
