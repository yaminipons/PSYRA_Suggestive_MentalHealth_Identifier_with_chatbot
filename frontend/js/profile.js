/**
 * User Profile, Preferences, Password Change, Logout, and Confirmed Account Deletion.
 */
document.addEventListener('DOMContentLoaded', async () => {
  const status = await window.Psyra.requireAuth();
  if (!status) return;

  window.Psyra.renderAppNavbar('profile');
  window.Psyra.renderFooter();

  const profileStats = document.getElementById('profileStats');
  const profileAlert = document.getElementById('profileAlert');
  const prefsAlert = document.getElementById('prefsAlert');
  const passwordAlert = document.getElementById('passwordAlert');
  const deleteAlert = document.getElementById('deleteAlert');

  const fullNameInput = document.getElementById('profileFullName');
  const emailInput = document.getElementById('profileEmail');
  const prefTheme = document.getElementById('prefTheme');
  const prefMusic = document.getElementById('prefMusic');
  const prefAllowContext = document.getElementById('prefAllowContext');
  const prefAllowHistory = document.getElementById('prefAllowHistory');

  const deleteModal = document.getElementById('deleteAccountModal');

  function showBox(el, msg, isError = false) {
    el.textContent = msg;
    el.className = `alert ${isError ? 'alert-error' : 'alert-success'}`;
  }

  async function loadProfileAndPreferences() {
    try {
      const [profile, prefs] = await Promise.all([
        window.Psyra.apiFetch('/api/profile'),
        window.Psyra.apiFetch('/api/preferences')
      ]);

      fullNameInput.value = profile.fullName;
      emailInput.value = profile.email;
      profileStats.innerHTML = `
        <strong>${window.Psyra.escapeHtml(profile.fullName)}</strong> (${window.Psyra.escapeHtml(profile.email)})<br/>
        <span class="form-hint" style="margin:0;">
          Member since ${window.Psyra.formatDateTime(profile.createdAt)} •
          ${profile.totalAssessments} check-ins • ${profile.totalJournalEntries} journal entries
        </span>
      `;

      prefTheme.value = prefs.theme || 'light';
      prefMusic.value = prefs.musicPreference || 'RELAXING';
      prefAllowContext.checked = Boolean(prefs.allowAssessmentContext);
      prefAllowHistory.checked = Boolean(prefs.allowChatHistory);
      window.Psyra.applyTheme(prefTheme.value);
    } catch (err) {
      showBox(profileAlert, err.message, true);
    }
  }

  document.getElementById('profileForm').addEventListener('submit', async (e) => {
    e.preventDefault();
    profileAlert.className = 'alert hidden';
    const fullName = fullNameInput.value.trim();
    const email = emailInput.value.trim();

    if (fullName.length < 2 || !email) {
      showBox(profileAlert, 'Please enter a valid display name and email address.', true);
      return;
    }

    const btn = document.getElementById('saveProfileBtn');
    btn.disabled = true;
    try {
      await window.Psyra.apiFetch('/api/profile', {
        method: 'PUT',
        body: JSON.stringify({ fullName, email })
      });
      showBox(profileAlert, 'Profile updated successfully.');
      await loadProfileAndPreferences();
    } catch (err) {
      showBox(profileAlert, err.message, true);
    } finally {
      btn.disabled = false;
    }
  });

  document.getElementById('preferencesForm').addEventListener('submit', async (e) => {
    e.preventDefault();
    prefsAlert.className = 'alert hidden';
    const btn = document.getElementById('savePrefsBtn');
    btn.disabled = true;

    try {
      const updated = await window.Psyra.apiFetch('/api/preferences', {
        method: 'PUT',
        body: JSON.stringify({
          theme: prefTheme.value,
          musicPreference: prefMusic.value,
          allowAssessmentContext: prefAllowContext.checked,
          allowChatHistory: prefAllowHistory.checked
        })
      });
      window.Psyra.applyTheme(updated.theme);
      showBox(prefsAlert, 'Preferences saved.');
    } catch (err) {
      showBox(prefsAlert, err.message, true);
    } finally {
      btn.disabled = false;
    }
  });

  document.getElementById('passwordForm').addEventListener('submit', async (e) => {
    e.preventDefault();
    passwordAlert.className = 'alert hidden';

    const currentPassword = document.getElementById('currentPassword').value;
    const newPassword = document.getElementById('newPassword').value;
    const confirmNewPassword = document.getElementById('confirmNewPassword').value;

    if (newPassword !== confirmNewPassword) {
      showBox(passwordAlert, 'New password and confirmation do not match.', true);
      return;
    }

    const btn = document.getElementById('changePasswordBtn');
    btn.disabled = true;
    try {
      const res = await window.Psyra.apiFetch('/api/profile/password', {
        method: 'PUT',
        body: JSON.stringify({ currentPassword, newPassword, confirmNewPassword })
      });
      document.getElementById('passwordForm').reset();
      showBox(passwordAlert, res.message || 'Password updated.');
    } catch (err) {
      showBox(passwordAlert, err.message, true);
    } finally {
      btn.disabled = false;
    }
  });

  document.getElementById('profileLogoutBtn').addEventListener('click', async () => {
    try {
      await window.Psyra.apiFetch('/api/auth/logout', { method: 'POST' });
      window.location.href = 'login.html';
    } catch (err) {
      window.Psyra.showToast(err.message, 'error');
    }
  });

  document.getElementById('openDeleteModalBtn').addEventListener('click', () => {
    deleteAlert.className = 'alert hidden';
    document.getElementById('deleteConfirmPassword').value = '';
    deleteModal.classList.remove('hidden');
  });

  document.getElementById('cancelDeleteBtn').addEventListener('click', () => {
    deleteModal.classList.add('hidden');
  });

  document.getElementById('deleteAccountForm').addEventListener('submit', async (e) => {
    e.preventDefault();
    deleteAlert.className = 'alert hidden';
    const currentPassword = document.getElementById('deleteConfirmPassword').value;

    const btn = document.getElementById('confirmDeleteBtn');
    btn.disabled = true;
    try {
      await window.Psyra.apiFetch('/api/profile', {
        method: 'DELETE',
        body: JSON.stringify({ currentPassword })
      });
      window.location.href = 'index.html';
    } catch (err) {
      showBox(deleteAlert, err.message, true);
      btn.disabled = false;
    }
  });

  await loadProfileAndPreferences();
});
