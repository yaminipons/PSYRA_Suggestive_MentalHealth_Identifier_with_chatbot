/**
 * Assessment History page: chronological timeline, category filtering, and detailed Q&A modal.
 */
document.addEventListener('DOMContentLoaded', async () => {
  const status = await window.Psyra.requireAuth();
  if (!status) return;

  window.Psyra.renderAppNavbar('history');
  window.Psyra.renderFooter();

  const timeline = document.getElementById('historyTimeline');
  const filterBtns = document.querySelectorAll('#historyFilters [data-cat]');
  const detailModal = document.getElementById('detailModal');
  const modalBody = document.getElementById('modalBody');
  const closeModalBtn = document.getElementById('closeModalBtn');

  let activeCategory = 'ALL';

  async function loadHistory(category) {
    const query = category && category !== 'ALL' ? `?category=${encodeURIComponent(category)}` : '';
    try {
      const items = await window.Psyra.apiFetch(`/api/assessments/history${query}`);
      if (!items || items.length === 0) {
        timeline.innerHTML = '<div class="soft-panel"><p style="margin:0;">No assessments found for this category.</p></div>';
        return;
      }

      timeline.innerHTML = items
        .map((item) => {
          const meta = window.Psyra.emotionMeta(item.emotionCategory);
          return `
            <article class="soft-panel timeline-card">
              <div style="flex:1; min-width:240px;">
                <div style="display:flex; align-items:center; gap:0.65rem; flex-wrap:wrap; margin-bottom:0.45rem;">
                  <span class="pill ${meta.pillClass}">${meta.icon} ${window.Psyra.escapeHtml(item.categoryLabel)}</span>
                  <span class="form-hint" style="margin:0;">Score: <strong>${item.totalScore}/25</strong> • ${window.Psyra.formatDateTime(item.createdAt)}</span>
                </div>
                <p style="margin:0 0 0.35rem; font-weight:600; color:var(--text-primary);">${window.Psyra.escapeHtml(item.description)}</p>
                <p style="margin:0; font-size:0.88rem;">Suggested: ${item.recommendations.slice(0, 3).map(window.Psyra.escapeHtml).join(' • ')}</p>
              </div>
              <button type="button" class="btn btn-secondary btn-sm view-detail-btn" data-id="${item.assessmentId}">View Details</button>
            </article>
          `;
        })
        .join('');

      timeline.querySelectorAll('.view-detail-btn').forEach((btn) => {
        btn.addEventListener('click', () => openDetails(Number(btn.getAttribute('data-id'))));
      });
    } catch (err) {
      timeline.innerHTML = `<div class="alert alert-error">${window.Psyra.escapeHtml(err.message)}</div>`;
    }
  }

  async function openDetails(assessmentId) {
    try {
      const detail = await window.Psyra.apiFetch(`/api/assessments/${assessmentId}`);
      const meta = window.Psyra.emotionMeta(detail.emotionCategory);

      modalBody.innerHTML = `
        <div style="display:flex; align-items:center; gap:0.75rem; flex-wrap:wrap; margin-bottom:0.9rem;">
          <span class="pill ${meta.pillClass}">${meta.icon} ${window.Psyra.escapeHtml(detail.categoryLabel)}</span>
          <span class="form-hint" style="margin:0;">Total Score: <strong>${detail.totalScore}/25</strong> • ${window.Psyra.formatDateTime(detail.createdAt)}</span>
        </div>
        <p>${window.Psyra.escapeHtml(detail.supportiveMessage)}</p>

        <h3 style="font-size:1rem; margin-top:1rem;">Your 5 Responses</h3>
        <div style="display:grid; gap:0.55rem; margin-bottom:1.1rem;">
          ${detail.answers
            .map(
              (a) => `
            <div class="soft-panel" style="padding:0.75rem;">
              <strong style="display:block; font-size:0.9rem;">Q${a.questionNumber}. ${window.Psyra.escapeHtml(a.questionText)}</strong>
              <span style="font-size:0.88rem; color:var(--text-secondary);">Answer (${window.Psyra.escapeHtml(a.selectedOption)}): ${window.Psyra.escapeHtml(a.selectedOptionText)}</span>
            </div>
          `
            )
            .join('')}
        </div>

        <h3 style="font-size:1rem;">Recommended Activities</h3>
        <ul style="margin:0; padding-left:1.2rem; color:var(--text-secondary);">
          ${detail.recommendations.map((r) => `<li>${window.Psyra.escapeHtml(r)}</li>`).join('')}
        </ul>
      `;
      detailModal.classList.remove('hidden');
    } catch (err) {
      window.Psyra.showToast(err.message, 'error');
    }
  }

  closeModalBtn.addEventListener('click', () => detailModal.classList.add('hidden'));
  detailModal.addEventListener('click', (e) => {
    if (e.target === detailModal) detailModal.classList.add('hidden');
  });

  filterBtns.forEach((btn) => {
    btn.addEventListener('click', () => {
      activeCategory = btn.getAttribute('data-cat');
      filterBtns.forEach((b) => {
        b.className = b === btn ? 'btn btn-primary btn-sm' : 'btn btn-secondary btn-sm';
      });
      loadHistory(activeCategory);
    });
  });

  await loadHistory(activeCategory);
});
