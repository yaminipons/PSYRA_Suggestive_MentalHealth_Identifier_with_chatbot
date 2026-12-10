/**
 * Emotional Results Dashboard: displays greeting, latest category, chosen recommendations, and recent history.
 */
document.addEventListener('DOMContentLoaded', async () => {
  const status = await window.Psyra.requireAuth();
  if (!status) return;

  window.Psyra.renderAppNavbar('dashboard');
  window.Psyra.renderFooter();

  const firstName = status.user.fullName.split(' ')[0];
  document.getElementById('greetingHeading').textContent = `Welcome back, ${firstName}`;

  const latestBody = document.getElementById('latestResultBody');
  const recCard = document.getElementById('recommendationsCard');
  const activitiesGrid = document.getElementById('activitiesGrid');
  const saveActivitiesBtn = document.getElementById('saveActivitiesBtn');
  const recentHistoryList = document.getElementById('recentHistoryList');
  const retakeBtn = document.getElementById('retakeBtn');

  let savedPreferredActivities = [];
  try {
    const prefs = await window.Psyra.apiFetch('/api/preferences');
    if (prefs && Array.isArray(prefs.preferredActivities)) {
      savedPreferredActivities = prefs.preferredActivities;
    }
  } catch (_) {}

  let latest = null;
  try {
    latest = await window.Psyra.apiFetch('/api/assessments/latest');
  } catch (_) {}

  if (!latest) {
    window.PsyraMascot.render('dashboardMascot', { size: 135, mood: 'calm' });
    latestBody.innerHTML = `
      <div class="soft-panel" style="margin-top:0.75rem;">
        <p style="margin-bottom:0.75rem;">
          You haven't completed an emotional check-in yet. Take our gentle 5-question reflection to receive personalized suggestions.
        </p>
        <a href="/assessment.html" class="btn btn-primary btn-sm">Start 5-Question Check-In</a>
      </div>
    `;
    retakeBtn.textContent = 'Take First Check-In';
  } else {
    const meta = window.Psyra.emotionMeta(latest.emotionCategory);
    const mascotMood =
      latest.emotionCategory === 'HAPPY'
        ? 'happy'
        : latest.emotionCategory === 'LOW'
        ? 'comforting'
        : 'calm';
    window.PsyraMascot.render('dashboardMascot', { size: 145, mood: mascotMood });

    latestBody.innerHTML = `
      <div style="display:flex; align-items:center; gap:0.75rem; flex-wrap:wrap; margin:0.6rem 0 0.85rem;">
        <span class="pill ${meta.pillClass}">${meta.icon} ${window.Psyra.escapeHtml(latest.categoryLabel)}</span>
        <span class="form-hint" style="margin:0;">Wellness score: <strong>${latest.totalScore}/25</strong> • ${window.Psyra.formatDateTime(latest.createdAt)}</span>
      </div>
      <p style="font-weight:600; color:var(--text-primary); margin-bottom:0.45rem;">${window.Psyra.escapeHtml(latest.description)}</p>
      <p style="margin-bottom:0.6rem;">${window.Psyra.escapeHtml(latest.supportiveMessage)}</p>
      <p class="form-hint" style="margin:0;">${window.Psyra.escapeHtml(latest.disclaimer)}</p>
    `;

    recCard.classList.remove('hidden');
    activitiesGrid.innerHTML = latest.recommendations
      .map((activity) => {
        const checked = savedPreferredActivities.includes(activity) ? 'checked' : '';
        return `
          <label class="activity-item">
            <input type="checkbox" value="${window.Psyra.escapeHtml(activity)}" ${checked} />
            <span>${window.Psyra.escapeHtml(activity)}</span>
          </label>
        `;
      })
      .join('');

    saveActivitiesBtn.addEventListener('click', async () => {
      const chosen = Array.from(activitiesGrid.querySelectorAll('input[type="checkbox"]:checked')).map(
        (cb) => cb.value
      );
      saveActivitiesBtn.disabled = true;
      try {
        await window.Psyra.apiFetch('/api/preferences', {
          method: 'PUT',
          body: JSON.stringify({ preferredActivities: chosen })
        });
        window.Psyra.showToast('Preferred activities saved!');
      } catch (err) {
        window.Psyra.showToast(err.message, 'error');
      } finally {
        saveActivitiesBtn.disabled = false;
      }
    });
  }

  try {
    const history = await window.Psyra.apiFetch('/api/assessments/history');
    if (!history || history.length === 0) {
      recentHistoryList.innerHTML = '<p style="margin:0;">No check-ins recorded yet.</p>';
    } else {
      recentHistoryList.innerHTML = history
        .slice(0, 4)
        .map((item) => {
          const meta = window.Psyra.emotionMeta(item.emotionCategory);
          return `
            <div class="soft-panel timeline-card">
              <div>
                <div style="display:flex; align-items:center; gap:0.65rem; flex-wrap:wrap;">
                  <span class="pill ${meta.pillClass}">${meta.icon} ${window.Psyra.escapeHtml(item.categoryLabel)}</span>
                  <span class="form-hint" style="margin:0;">${window.Psyra.formatDateTime(item.createdAt)}</span>
                </div>
                <p style="margin:0.45rem 0 0; font-size:0.92rem;">${window.Psyra.escapeHtml(item.description)}</p>
              </div>
              <a href="/history.html" class="btn btn-ghost btn-sm">Details</a>
            </div>
          `;
        })
        .join('');
    }
  } catch (err) {
    recentHistoryList.innerHTML = `<p style="margin:0;">${window.Psyra.escapeHtml(err.message)}</p>`;
  }
});
