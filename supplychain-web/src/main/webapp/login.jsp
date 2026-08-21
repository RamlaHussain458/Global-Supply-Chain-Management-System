<%--
  Created by IntelliJ IDEA.
  User: hussa
  Date: 8/21/2026
  Time: 9:20 PM
  To change this template use File | Settings | File Templates.
--%>
<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <title>Global Supply Chain | Login</title>
    <style>
        * { box-sizing: border-box; }
        body { font-family: 'Segoe UI', Arial, sans-serif; background: #0f172a; margin: 0; height: 100vh; display: flex; align-items: center; justify-content: center; }
        .card { background: #1e293b; padding: 40px; border-radius: 12px; width: 360px; box-shadow: 0 10px 30px rgba(0,0,0,0.4); }
        .card h1 { color: #f1f5f9; font-size: 22px; margin: 0 0 4px; }
        .card p { color: #94a3b8; font-size: 13px; margin: 0 0 24px; }
        input { width: 100%; padding: 12px; margin-bottom: 14px; border-radius: 6px; border: 1px solid #334155; background: #0f172a; color: #f1f5f9; font-size: 14px; }
        input:focus { outline: none; border-color: #3b82f6; }
        button { width: 100%; padding: 12px; background: #3b82f6; color: white; border: none; border-radius: 6px; font-size: 15px; font-weight: 600; cursor: pointer; }
        button:hover { background: #2563eb; }
        #msg { color: #f87171; font-size: 13px; margin-top: 12px; text-align: center; min-height: 16px; }
    </style>
</head>
<body>
<div class="card">
    <h1>Global Supply Chain</h1>
    <p>Sign in to the logistics console</p>
    <input id="email" placeholder="Email" type="email">
    <input id="password" placeholder="Password" type="password">
    <button onclick="login()">Sign In</button>
    <div id="msg"></div>
</div>

<script>
    async function login() {
        const msg = document.getElementById('msg');
        msg.textContent = '';
        try {
            const res = await fetch('/supplychain/api/auth/login', {
                method: 'POST',
                headers: {'Content-Type': 'application/json'},
                body: JSON.stringify({
                    email: document.getElementById('email').value,
                    password: document.getElementById('password').value
                })
            });
            if (res.ok) {
                const data = await res.json();
                sessionStorage.setItem('token', data.accessToken);
                window.location.href = 'dashboard.jsp';
            } else {
                msg.textContent = 'Invalid email or password';
            }
        } catch (e) {
            msg.textContent = 'Could not reach server';
        }
    }
    document.addEventListener('keydown', e => { if (e.key === 'Enter') login(); });
</script>
</body>
</html>
