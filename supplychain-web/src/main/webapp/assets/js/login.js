function showTab(which) {
    const signInForm = document.getElementById('loginForm');
    const registerForm = document.getElementById('registerForm');
    const tabSignIn = document.getElementById('tabSignIn');
    const tabRegister = document.getElementById('tabRegister');
    document.getElementById('msg').textContent = '';
    clearFieldErrors(['email', 'password', 'regName', 'regEmail', 'regPassword']);

    if (which === 'signin') {
        signInForm.style.display = '';
        registerForm.style.display = 'none';
        tabSignIn.classList.add('active');
        tabRegister.classList.remove('active');
    } else {
        signInForm.style.display = 'none';
        registerForm.style.display = '';
        tabSignIn.classList.remove('active');
        tabRegister.classList.add('active');
    }
}

async function login() {
    const msg = document.getElementById('msg');
    msg.style.color = '';
    msg.textContent = '';

    const email = document.getElementById('email').value;
    const password = document.getElementById('password').value;

    const valid = validateForm([
        { id: 'email', value: email, checks: [V.required('Email is required'), V.email('Enter a valid email address')] },
        { id: 'password', value: password, checks: [V.required('Password is required')] }
    ]);
    if (!valid) return;

    try {
        const res = await fetch('api/auth/login', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ email, password })
        });
        if (res.ok) {
            const data = await res.json();
            sessionStorage.setItem('token', data.accessToken);
            window.location.href = 'dashboard.jsp';
        } else if (res.status === 400) {
            msg.textContent = await res.text() || 'Check the fields above';
        } else {
            msg.textContent = 'Invalid email or password';
        }
    } catch (e) {
        msg.textContent = 'Could not reach server';
    }
}

async function register() {
    const msg = document.getElementById('msg');
    msg.style.color = '';
    msg.textContent = '';

    const name = document.getElementById('regName').value;
    const email = document.getElementById('regEmail').value;
    const password = document.getElementById('regPassword').value;

    const valid = validateForm([
        { id: 'regName', value: name, checks: [V.required('Full name is required'), V.minLength(2, 'Name is too short')] },
        { id: 'regEmail', value: email, checks: [V.required('Email is required'), V.email('Enter a valid email address')] },
        { id: 'regPassword', value: password, checks: [V.required('Password is required'), V.minLength(8, 'Use at least 8 characters')] }
    ]);
    if (!valid) return;

    try {
        const res = await fetch('api/auth/register', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ name, email, password })
        });
        if (res.status === 201) {
            msg.style.color = 'var(--route-teal-d)';
            msg.textContent = 'Account created — you can sign in now.';
            showTab('signin');
            document.getElementById('email').value = email;
        } else if (res.status === 409) {
            msg.textContent = 'That email is already registered.';
        } else if (res.status === 400) {
            msg.textContent = await res.text() || 'Check the fields above';
        } else {
            msg.textContent = 'Could not create account.';
        }
    } catch (e) {
        msg.textContent = 'Could not reach server';
    }
}

document.getElementById('loginForm').addEventListener('submit', e => {
    e.preventDefault();
    login();
});

document.getElementById('registerForm').addEventListener('submit', e => {
    e.preventDefault();
    register();
});