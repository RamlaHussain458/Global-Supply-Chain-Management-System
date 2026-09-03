<%--
  Created by IntelliJ IDEA.
  User: hussa
  Date: 8/21/2026
  Time: 9:20 PM
  To change this template use File | Settings | File Templates.
--%>

<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Global Supply Chain | Sign In</title>
    <link rel="stylesheet" href="assets/css/app.css">
</head>
<body class="login-shell">
<div class="manifest-card">

    <h1>Global Supply Chain</h1>
    <p class="subtitle">Logistics Console | Access</p>

    <div class="tab-row">
        <button type="button" id="tabSignIn" class="tab active" onclick="showTab('signin')">Sign In</button>
        <button type="button" id="tabRegister" class="tab" onclick="showTab('register')">Register</button>
    </div>

    <form id="loginForm" novalidate>
        <label class="field-label" for="email">Email</label>
        <input id="email" name="email" type="email" autocomplete="username" required>

        <label class="field-label" for="password">Password</label>
        <input id="password" name="password" type="password" autocomplete="current-password" required>

        <button class="btn-primary" type="submit">Sign In</button>
    </form>

    <form id="registerForm" novalidate style="display:none">
        <label class="field-label" for="regName">Full Name</label>
        <input id="regName" name="regName" type="text" required>

        <label class="field-label" for="regEmail">Email</label>
        <input id="regEmail" name="regEmail" type="email" autocomplete="username" required>

        <label class="field-label" for="regPassword">Password</label>
        <input id="regPassword" name="regPassword" type="password" autocomplete="new-password" required minlength="8">

        <button class="btn-primary" type="submit">Create Account</button>
        <p class="form-note">New accounts start as <b>Customer</b>. The coordinator
            can change your role as needed (Customs Agent, Warehouse Manager,
            Vendor Rep) from the Team panel once you're registered.</p>
    </form>

    <div id="msg"></div>

</div>
<script src="assets/js/validation.js"></script>
<script src="assets/js/login.js"></script>
</body>
</html>

