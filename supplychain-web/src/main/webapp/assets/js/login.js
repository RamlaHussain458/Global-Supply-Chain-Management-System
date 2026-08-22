function showTab(which) {
    const signInForm = document.getElementById('loginForm');
    const registerForm = document.getElementById('registerForm');
    const tabSignIn = document.getElementById('tabSignIn');
    const tabRegister = document.getElementById('tabRegister');
    document.getElementById('msg').textContent = '';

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
    try {
        const res = await fetch('api/auth/login', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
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

async function register() {
    const msg = document.getElementById('msg');
    msg.style.color = '';
    msg.textContent = '';
    try {
        const res = await fetch('api/auth/register', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({
                name: document.getElementById('regName').value,
                email: document.getElementById('regEmail').value,
                password: document.getElementById('regPassword').value
            })
        });
        if (res.status === 201) {
            msg.style.color = 'var(--route-teal-d)';
            msg.textContent = 'Account created — you can sign in now.';
            showTab('signin');
            document.getElementById('email').value = document.getElementById('regEmail').value;
        } else if (res.status === 409) {
            msg.textContent = 'That email is already registered.';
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