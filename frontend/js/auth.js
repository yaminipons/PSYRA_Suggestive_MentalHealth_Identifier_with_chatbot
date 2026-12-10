/**
 * Login & Registration client-side validation and Fetch API integration.
 */
document.addEventListener('DOMContentLoaded', async () => {
  if (window.PsyraMascot) {
    window.PsyraMascot.render('authBrandMascot', { size: 28, mood: 'calm' });
    window.PsyraMascot.render('authHeroMascot', { size: 84, mood: 'happy' });
  }
  window.Psyra.renderFooter();

  document.querySelector('[data-theme-toggle]')?.addEventListener('click', () => {
    window.Psyra.toggleTheme(false);
  });

  document.querySelectorAll('[data-toggle-pw]').forEach((btn) => {
    btn.addEventListener('click', () => {
      const target = document.getElementById(btn.getAttribute('data-toggle-pw'));
      if (!target) return;
      const isPassword = target.type === 'password';
      target.type = isPassword ? 'text' : 'password';
      btn.textContent = isPassword ? 'Hide' : 'Show';
    });
  });

  // Redirect already authenticated users cleanly
  try {
    const status = await window.Psyra.apiFetch('/api/auth/me');
    if (status && status.authenticated) {
      window.location.href = status.hasCompletedAssessment ? 'dashboard.html' : 'assessment.html';
      return;
    }
  } catch (_) {}

  const alertBox = document.getElementById('authAlert');

  function clearErrors() {
    if (alertBox) {
      alertBox.classList.add('hidden');
      alertBox.textContent = '';
    }
    document.querySelectorAll('.field-error').forEach((el) => {
      el.textContent = '';
    });
  }

  function showAlert(message) {
    if (alertBox) {
      alertBox.textContent = message;
      alertBox.classList.remove('hidden');
    }
  }

  function setFieldError(field, message) {
    const el = document.getElementById(`err-${field}`);
    if (el) el.textContent = message;
  }

  const loginForm = document.getElementById('loginForm');
  if (loginForm) {
    loginForm.addEventListener('submit', async (e) => {
      e.preventDefault();
      clearErrors();

      const email = document.getElementById('email').value.trim();
      const password = document.getElementById('password').value;

      let valid = true;
      if (!email || !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
        setFieldError('email', 'Please enter a valid email address.');
        valid = false;
      }
      if (!password) {
        setFieldError('password', 'Password is required.');
        valid = false;
      }
      if (!valid) return;

      const btn = document.getElementById('loginSubmitBtn');
      btn.disabled = true;
      btn.textContent = 'Signing in...';

      try {
        const user = await window.Psyra.apiFetch('/api/auth/login', {
          method: 'POST',
          body: JSON.stringify({ email, password })
        });
        if (user && user.theme) {
          window.Psyra.applyTheme(user.theme);
        }
        const params = new URLSearchParams(window.location.search);
        const redirect = params.get('redirect');
        if (redirect && !/^https?:\/\//i.test(redirect) && !redirect.startsWith('//')) {
          window.location.href = redirect.replace(/^\/+/, '');
          return;
        }
        const status = await window.Psyra.apiFetch('/api/auth/me');
        window.location.href = status && status.hasCompletedAssessment ? 'dashboard.html' : 'assessment.html';
      } catch (err) {
        showAlert(err.message);
        if (err.fieldErrors) {
          Object.entries(err.fieldErrors).forEach(([field, msg]) => setFieldError(field, msg));
        }
      } finally {
        btn.disabled = false;
        btn.textContent = 'Log In';
      }
    });
  }

  const registerForm = document.getElementById('registerForm');
  if (registerForm) {
    registerForm.addEventListener('submit', async (e) => {
      e.preventDefault();
      clearErrors();

      const fullName = document.getElementById('fullName').value.trim();
      const email = document.getElementById('email').value.trim();
      const password = document.getElementById('password').value;
      const confirmPassword = document.getElementById('confirmPassword').value;

      let valid = true;
      if (fullName.length < 2) {
        setFieldError('fullName', 'Full name must be at least 2 characters.');
        valid = false;
      }
      if (!email || !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
        setFieldError('email', 'Please enter a valid email address.');
        valid = false;
      }
      if (!/^(?=.*[a-z])(?=.*[A-Z])(?=.*\d).{8,72}$/.test(password)) {
        setFieldError('password', 'Password needs 8+ chars with uppercase, lowercase, and a number.');
        valid = false;
      }
      if (password !== confirmPassword) {
        setFieldError('confirmPassword', 'Passwords do not match.');
        valid = false;
      }
      if (!valid) return;

      const btn = document.getElementById('registerSubmitBtn');
      btn.disabled = true;
      btn.textContent = 'Creating your space...';

      try {
        await window.Psyra.apiFetch('/api/auth/register', {
          method: 'POST',
          body: JSON.stringify({ fullName, email, password, confirmPassword })
        });
        window.location.href = 'assessment.html';
      } catch (err) {
        showAlert(err.message);
        if (err.fieldErrors) {
          Object.entries(err.fieldErrors).forEach(([field, msg]) => setFieldError(field, msg));
        }
      } finally {
        btn.disabled = false;
        btn.textContent = 'Create Account';
      }
    });
  }
});
