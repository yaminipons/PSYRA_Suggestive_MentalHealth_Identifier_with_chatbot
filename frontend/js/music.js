/**
 * Mood-aware Music Recommendations module with external Spotify and YouTube links.
 */
document.addEventListener('DOMContentLoaded', async () => {
  const status = await window.Psyra.requireAuth();
  if (!status) return;

  window.Psyra.renderAppNavbar('music');
  window.Psyra.renderFooter();

  const grid = document.getElementById('musicCardsGrid');
  const moodNote = document.getElementById('musicMoodNote');
  const tabs = document.querySelectorAll('#musicFilterTabs [data-cat]');

  let activeCategory = 'ALL';

  function categoryBadgeClass(cat) {
    switch (cat) {
      case 'HAPPY_UPLIFTING': return 'pill-happy';
      case 'STRESS_RELIEF': return 'pill-peach';
      case 'COMFORT_PEACEFUL': return 'pill-pink';
      case 'FOCUS_CONCENTRATION': return 'pill-lavender';
      default: return 'pill-green';
    }
  }

  async function loadMusic(category) {
    const query = category && category !== 'ALL' ? `?category=${encodeURIComponent(category)}` : '';
    try {
      const data = await window.Psyra.apiFetch(`/api/music/recommendations${query}`);
      if (data.latestEmotion) {
        const meta = window.Psyra.emotionMeta(data.latestEmotion);
        moodNote.innerHTML = `Based on your latest check-in (<span class="pill ${meta.pillClass}">${meta.icon} ${window.Psyra.escapeHtml(meta.label)}</span>), we've highlighted playlists tailored for this moment. All links open in a new tab.`;
      }

      if (!data.recommendations || data.recommendations.length === 0) {
        grid.innerHTML = '<div class="card"><p>No playlists matched this category.</p></div>';
        return;
      }

      grid.innerHTML = data.recommendations
        .map((item) => {
          const badge = categoryBadgeClass(item.category);
          const recBadge = item.recommendedForMood
            ? '<span class="pill pill-peach">✨ Recommended for your mood</span>'
            : '';
          return `
            <article class="card card-interactive" style="display:flex; flex-direction:column; justify-content:space-between; gap:1rem;">
              <div>
                <div style="display:flex; justify-content:space-between; align-items:center; gap:0.5rem; flex-wrap:wrap; margin-bottom:0.75rem;">
                  <span class="pill ${badge}">${window.Psyra.escapeHtml(item.categoryLabel)}</span>
                  ${recBadge}
                </div>
                <h3>${window.Psyra.escapeHtml(item.title)}</h3>
                <p class="form-hint" style="margin-top:-0.25rem; margin-bottom:0.65rem;">${window.Psyra.escapeHtml(item.subtitle)}</p>
                <p style="margin-bottom:0;">${window.Psyra.escapeHtml(item.description)}</p>
              </div>
              <div style="display:flex; gap:0.65rem; flex-wrap:wrap;">
                <a href="${window.Psyra.escapeHtml(item.spotifyUrl)}" target="_blank" rel="noopener noreferrer" class="btn btn-primary btn-sm">Open on Spotify ↗</a>
                <a href="${window.Psyra.escapeHtml(item.youtubeUrl)}" target="_blank" rel="noopener noreferrer" class="btn btn-secondary btn-sm">Open on YouTube ↗</a>
              </div>
            </article>
          `;
        })
        .join('');
    } catch (err) {
      grid.innerHTML = `<div class="alert alert-error">${window.Psyra.escapeHtml(err.message)}</div>`;
    }
  }

  tabs.forEach((btn) => {
    btn.addEventListener('click', () => {
      activeCategory = btn.getAttribute('data-cat');
      tabs.forEach((b) => {
        b.className = b === btn ? 'btn btn-primary btn-sm' : 'btn btn-secondary btn-sm';
      });
      loadMusic(activeCategory);
    });
  });

  await loadMusic(activeCategory);
});
