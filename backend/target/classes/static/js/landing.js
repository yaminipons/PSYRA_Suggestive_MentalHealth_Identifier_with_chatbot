/**
 * Landing page interactions: mascot rendering, auth-aware Get Started routing, and mobile nav.
 */
document.addEventListener('DOMContentLoaded', async () => {
  if (window.PsyraMascot) {
    window.PsyraMascot.render('heroMascot', { size: 225, mood: 'happy' });
    window.PsyraMascot.render('navBrandMascot', { size: 28, mood: 'calm' });
  }

  document.querySelector('[data-theme-toggle]')?.addEventListener('click', () => {
    window.Psyra.toggleTheme(false);
  });

  document.getElementById('landingMenuBtn')?.addEventListener('click', () => {
    document.getElementById('landingNavLinks')?.classList.toggle('open');
  });

  let isAuthenticated = false;
  try {
    const status = await window.Psyra.apiFetch('/api/auth/me');
    if (status && status.authenticated) {
      isAuthenticated = true;
      if (status.user && status.user.theme) {
        window.Psyra.applyTheme(status.user.theme);
      }
      const loginLink = document.getElementById('navLoginLink');
      const regLink = document.getElementById('navRegisterLink');
      if (loginLink) {
        loginLink.textContent = 'Dashboard';
        loginLink.href = '/dashboard.html';
      }
      if (regLink) {
        regLink.textContent = 'Open PSYRA';
        regLink.href = status.hasCompletedAssessment ? '/dashboard.html' : '/assessment.html';
      }
      const bottomCta = document.getElementById('bottomCtaBtn');
      if (bottomCta) {
        bottomCta.textContent = 'Go to Dashboard';
        bottomCta.href = '/dashboard.html';
      }
    }
  } catch (_) {
    // Public landing page works cleanly even when unauthenticated
  }

  document.getElementById('heroGetStartedBtn')?.addEventListener('click', () => {
    window.location.href = isAuthenticated ? '/dashboard.html' : '/register.html';
  });
});
