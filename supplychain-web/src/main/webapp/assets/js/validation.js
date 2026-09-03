function showFieldError(inputId, message) {
    clearFieldError(inputId);
    const input = document.getElementById(inputId);
    if (!input) return;
    input.classList.add('input-error');
    const err = document.createElement('div');
    err.className = 'field-error';
    err.id = inputId + '-error';
    err.textContent = message;
    input.insertAdjacentElement('afterend', err);
}

function clearFieldError(inputId) {
    const input = document.getElementById(inputId);
    if (input) input.classList.remove('input-error');
    const existing = document.getElementById(inputId + '-error');
    if (existing) existing.remove();
}

function clearFieldErrors(ids) {
    ids.forEach(clearFieldError);
}

function isValidEmail(v) {
    return /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test((v || '').trim());
}

function validateForm(rules) {
    let allValid = true;
    rules.forEach(rule => {
        clearFieldError(rule.id);
        for (const check of rule.checks) {
            if (!check.test(rule.value)) {
                showFieldError(rule.id, check.message);
                allValid = false;
                break;
            }
        }
    });
    return allValid;
}

const V = {
    required: (message) => ({ test: v => v !== null && v !== undefined && String(v).trim() !== '', message }),
    minLength: (n, message) => ({ test: v => String(v || '').trim().length >= n, message }),
    email: (message) => ({ test: v => isValidEmail(v), message }),
    positiveNumber: (message) => ({ test: v => !isNaN(v) && Number(v) > 0, message }),
    nonNegativeNumber: (message) => ({ test: v => !isNaN(v) && Number(v) >= 0, message }),
    notEqualTo: (otherValueFn, message) => ({ test: v => String(v || '').trim().toLowerCase() !== String(otherValueFn() || '').trim().toLowerCase(), message })
};