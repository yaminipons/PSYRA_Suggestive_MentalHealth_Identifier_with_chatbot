/**
 * Personal Journal CRUD UI with friendly prompts, date filtering, and chronological sorting.
 */
document.addEventListener('DOMContentLoaded', async () => {
  const status = await window.Psyra.requireAuth();
  if (!status) return;

  window.Psyra.renderAppNavbar('journal');
  window.Psyra.renderFooter();

  const journalForm = document.getElementById('journalForm');
  const journalFormTitle = document.getElementById('journalFormTitle');
  const editingIdInput = document.getElementById('editingJournalId');
  const titleInput = document.getElementById('journalTitle');
  const contentInput = document.getElementById('journalContent');
  const saveJournalBtn = document.getElementById('saveJournalBtn');
  const cancelEditBtn = document.getElementById('cancelEditBtn');
  const journalError = document.getElementById('journalError');
  const promptsList = document.getElementById('journalPromptsList');
  const entriesList = document.getElementById('journalEntriesList');
  const filterFrom = document.getElementById('filterFrom');
  const filterTo = document.getElementById('filterTo');
  const sortOrder = document.getElementById('sortOrder');

  let loadedEntries = [];

  function showError(msg) {
    journalError.textContent = msg;
    journalError.classList.remove('hidden');
  }

  function clearError() {
    journalError.classList.add('hidden');
    journalError.textContent = '';
  }

  function resetForm() {
    editingIdInput.value = '';
    titleInput.value = '';
    contentInput.value = '';
    journalFormTitle.textContent = 'New Journal Entry';
    saveJournalBtn.textContent = 'Save Entry';
    cancelEditBtn.classList.add('hidden');
    clearError();
  }

  async function loadPrompts() {
    try {
      const prompts = await window.Psyra.apiFetch('/api/journal/prompts');
      promptsList.innerHTML = prompts
        .map(
          (prompt) => `
          <button type="button" class="session-item prompt-select-btn" data-prompt="${window.Psyra.escapeHtml(prompt)}">
            <span>💭 ${window.Psyra.escapeHtml(prompt)}</span>
          </button>
        `
        )
        .join('');

      promptsList.querySelectorAll('.prompt-select-btn').forEach((btn) => {
        btn.addEventListener('click', () => {
          titleInput.value = btn.getAttribute('data-prompt');
          contentInput.focus();
        });
      });
    } catch (_) {}
  }

  async function loadEntries() {
    const params = new URLSearchParams();
    params.set('sort', sortOrder.value);
    if (filterFrom.value) params.set('from', filterFrom.value);
    if (filterTo.value) params.set('to', filterTo.value);

    try {
      loadedEntries = await window.Psyra.apiFetch(`/api/journal?${params.toString()}`);
      if (!loadedEntries || loadedEntries.length === 0) {
        entriesList.innerHTML = '<div class="soft-panel"><p style="margin:0;">No journal entries found for the selected range.</p></div>';
        return;
      }

      entriesList.innerHTML = loadedEntries
        .map(
          (entry) => `
          <article class="soft-panel" style="display:grid; gap:0.65rem;">
            <div style="display:flex; justify-content:space-between; align-items:flex-start; gap:1rem; flex-wrap:wrap;">
              <div>
                <h3 style="margin:0 0 0.25rem;">${window.Psyra.escapeHtml(entry.title)}</h3>
                <span class="form-hint" style="margin:0;">Created ${window.Psyra.formatDateTime(entry.createdAt)}${
                  entry.updatedAt && entry.updatedAt !== entry.createdAt
                    ? ` • Edited ${window.Psyra.formatDateTime(entry.updatedAt)}`
                    : ''
                }</span>
              </div>
              <div style="display:flex; gap:0.5rem;">
                <button type="button" class="btn btn-secondary btn-sm edit-entry-btn" data-id="${entry.journalId}">Edit</button>
                <button type="button" class="btn btn-danger btn-sm delete-entry-btn" data-id="${entry.journalId}">Delete</button>
              </div>
            </div>
            <p style="margin:0; white-space:pre-wrap;">${window.Psyra.escapeHtml(entry.content)}</p>
          </article>
        `
        )
        .join('');

      entriesList.querySelectorAll('.edit-entry-btn').forEach((btn) => {
        btn.addEventListener('click', () => {
          const id = Number(btn.getAttribute('data-id'));
          const found = loadedEntries.find((item) => item.journalId === id);
          if (!found) return;
          editingIdInput.value = String(found.journalId);
          titleInput.value = found.title;
          contentInput.value = found.content;
          journalFormTitle.textContent = 'Edit Journal Entry';
          saveJournalBtn.textContent = 'Update Entry';
          cancelEditBtn.classList.remove('hidden');
          window.scrollTo({ top: 0, behavior: 'smooth' });
        });
      });

      entriesList.querySelectorAll('.delete-entry-btn').forEach((btn) => {
        btn.addEventListener('click', async () => {
          const id = Number(btn.getAttribute('data-id'));
          if (!window.confirm('Are you sure you want to delete this journal entry?')) return;
          try {
            await window.Psyra.apiFetch(`/api/journal/${id}`, { method: 'DELETE' });
            if (Number(editingIdInput.value) === id) {
              resetForm();
            }
            window.Psyra.showToast('Journal entry deleted.');
            await loadEntries();
          } catch (err) {
            window.Psyra.showToast(err.message, 'error');
          }
        });
      });
    } catch (err) {
      entriesList.innerHTML = `<div class="alert alert-error">${window.Psyra.escapeHtml(err.message)}</div>`;
    }
  }

  journalForm.addEventListener('submit', async (e) => {
    e.preventDefault();
    clearError();

    const title = titleInput.value.trim();
    const content = contentInput.value.trim();
    if (!title || !content) {
      showError('Both title and journal content are required.');
      return;
    }

    saveJournalBtn.disabled = true;
    const editingId = editingIdInput.value;

    try {
      if (editingId) {
        await window.Psyra.apiFetch(`/api/journal/${editingId}`, {
          method: 'PUT',
          body: JSON.stringify({ title, content })
        });
        window.Psyra.showToast('Journal entry updated!');
      } else {
        await window.Psyra.apiFetch('/api/journal', {
          method: 'POST',
          body: JSON.stringify({ title, content })
        });
        window.Psyra.showToast('Journal entry saved!');
      }
      resetForm();
      await loadEntries();
    } catch (err) {
      showError(err.message);
    } finally {
      saveJournalBtn.disabled = false;
    }
  });

  cancelEditBtn.addEventListener('click', resetForm);
  document.getElementById('applyFilterBtn').addEventListener('click', loadEntries);
  sortOrder.addEventListener('change', loadEntries);
  document.getElementById('clearFilterBtn').addEventListener('click', () => {
    filterFrom.value = '';
    filterTo.value = '';
    sortOrder.value = 'desc';
    loadEntries();
  });

  await Promise.all([loadPrompts(), loadEntries()]);
});
