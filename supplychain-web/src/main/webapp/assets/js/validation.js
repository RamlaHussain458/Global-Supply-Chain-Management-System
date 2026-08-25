// Shared client-side validation helpers. Client-side checks are for instant
// feedback only — every one of these rules is re-checked server-side too
// (a browser's `required` attribute is trivial to bypass with a raw HTTP
// call), so this file is purely about UX, not security.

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

/**
 * rules: array of { id, value, checks: [{ test: fn(value) => bool, message }] }
 * Runs every check for every field (so the person sees all problems at
 * once, not one at a time), returns true if every field passed.
 */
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