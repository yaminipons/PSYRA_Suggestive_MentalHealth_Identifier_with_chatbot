/**
 * PSYRA AI Companion UI: manages Grok chat requests, typing indicator, suggested prompts,
 * consent toggles, and optional saved chat sessions.
 */
document.addEventListener('DOMContentLoaded', async () => {
  const status = await window.Psyra.requireAuth();
  if (!status) return;

  window.Psyra.renderAppNavbar('chat');
  window.Psyra.renderFooter();
  window.PsyraMascot.render('chatSidebarMascot', { size: 96, mood: 'calm' });
  window.PsyraMascot.render('chatHeaderMascot', { size: 40, mood: 'happy' });

  const chatMessagesEl = document.getElementById('chatMessages');
  const chatForm = document.getElementById('chatForm');
  const chatInput = document.getElementById('chatInput');
  const chatSendBtn = document.getElementById('chatSendBtn');
  const shareContextToggle = document.getElementById('shareContextToggle');
  const saveHistoryToggle = document.getElementById('saveHistoryToggle');
  const savedSessionsList = document.getElementById('savedSessionsList');
  const newConversationBtn = document.getElementById('newConversationBtn');
  const clearChatBtn = document.getElementById('clearChatBtn');
  const grokStatusBadge = document.getElementById('grokStatusBadge');
  const chatConfigAlert = document.getElementById('chatConfigAlert');
  const crisisAlertBanner = document.getElementById('crisisAlertBanner');

  let activeSessionId = null;
  let localTurns = []; // { role: 'user'|'assistant', content: string, crisis?: boolean }
  let isSending = false;

  function addWelcomeGreeting() {
    chatMessagesEl.innerHTML = '';
    appendBubble(
      'assistant',
      `Hi ${status.user.fullName.split(' ')[0]}, I'm PSYRA. Whatever emotion you're carrying today—calm, overwhelmed, joyful, or low—you're welcome here. What feels most present for you right now?`
    );
  }

  function appendBubble(role, text, isCrisis = false) {
    const row = document.createElement('div');
    row.className = `msg-row ${role}${isCrisis ? ' crisis' : ''}`;

    const bubble = document.createElement('div');
    bubble.className = 'msg-bubble';
    bubble.textContent = text;

    row.appendChild(bubble);
    chatMessagesEl.appendChild(row);
    chatMessagesEl.scrollTop = chatMessagesEl.scrollHeight;
  }

  function showTypingIndicator() {
    removeTypingIndicator();
    const row = document.createElement('div');
    row.id = 'typingIndicatorRow';
    row.className = 'msg-row assistant';
    row.innerHTML = `
      <div class="msg-bubble">
        <div class="typing-dots" aria-label="PSYRA is thinking">
          <span></span><span></span><span></span>
        </div>
      </div>
    `;
    chatMessagesEl.appendChild(row);
    chatMessagesEl.scrollTop = chatMessagesEl.scrollHeight;
  }

  function removeTypingIndicator() {
    document.getElementById('typingIndicatorRow')?.remove();
  }

  async function loadGrokStatus() {
    try {
      const info = await window.Psyra.apiFetch('/api/chat/status');
      if (info.configured) {
        grokStatusBadge.className = 'pill pill-green';
        grokStatusBadge.textContent = `Grok Connected (${info.model})`;
        chatConfigAlert.classList.add('hidden');
      } else {
        grokStatusBadge.className = 'pill pill-peach';
        grokStatusBadge.textContent = 'Grok Key Not Set';
        chatConfigAlert.textContent =
          'Grok AI is currently unconfigured: set the GROK_API_KEY environment variable on the backend server to enable live AI replies. Crisis safety support remains active.';
        chatConfigAlert.classList.remove('hidden');
      }
    } catch (_) {
      grokStatusBadge.textContent = 'Status Unavailable';
    }
  }

  async function loadPreferences() {
    try {
      const prefs = await window.Psyra.apiFetch('/api/preferences');
      shareContextToggle.checked = Boolean(prefs.allowAssessmentContext);
      saveHistoryToggle.checked = Boolean(prefs.allowChatHistory);
    } catch (_) {}
  }

  async function syncConsentPrefs() {
    try {
      await window.Psyra.apiFetch('/api/preferences', {
        method: 'PUT',
        body: JSON.stringify({
          allowAssessmentContext: shareContextToggle.checked,
          allowChatHistory: saveHistoryToggle.checked
        })
      });
    } catch (_) {}
  }

  async function loadSavedSessions() {
    try {
      const sessions = await window.Psyra.apiFetch('/api/chat/sessions');
      if (!sessions || sessions.length === 0) {
        savedSessionsList.innerHTML = '<p class="form-hint" style="margin:0;">No saved conversations yet.</p>';
        return;
      }
      savedSessionsList.innerHTML = sessions
        .map(
          (s) => `
          <button type="button" class="session-item ${s.sessionId === activeSessionId ? 'active' : ''}" data-session-id="${s.sessionId}">
            <span style="overflow:hidden; text-overflow:ellipsis; white-space:nowrap;">${window.Psyra.escapeHtml(s.sessionTitle)}</span>
          </button>
        `
        )
        .join('');

      savedSessionsList.querySelectorAll('.session-item').forEach((btn) => {
        btn.addEventListener('click', async () => {
          const id = Number(btn.getAttribute('data-session-id'));
          await openSession(id);
        });
      });
    } catch (_) {}
  }

  async function openSession(sessionId) {
    try {
      const msgs = await window.Psyra.apiFetch(`/api/chat/sessions/${sessionId}/messages`);
      activeSessionId = sessionId;
      localTurns = [];
      chatMessagesEl.innerHTML = '';
      crisisAlertBanner.classList.add('hidden');
      if (!msgs || msgs.length === 0) {
        addWelcomeGreeting();
      } else {
        msgs.forEach((m) => {
          const role = m.sender === 'ASSISTANT' ? 'assistant' : 'user';
          appendBubble(role, m.content);
          localTurns.push({ role, content: m.content });
        });
      }
      await loadSavedSessions();
    } catch (err) {
      window.Psyra.showToast(err.message, 'error');
    }
  }

  async function sendMessage(text) {
    const trimmed = text.trim();
    if (!trimmed || isSending) return;

    isSending = true;
    chatSendBtn.disabled = true;
    chatInput.value = '';
    chatInput.style.height = 'auto';

    appendBubble('user', trimmed);
    showTypingIndicator();

    try {
      const response = await window.Psyra.apiFetch('/api/chat', {
        method: 'POST',
        body: JSON.stringify({
          sessionId: activeSessionId,
          message: trimmed,
          shareAssessmentContext: shareContextToggle.checked,
          saveHistory: saveHistoryToggle.checked,
          recentTurns: localTurns.slice(-12).map((t) => ({ role: t.role, content: t.content }))
        })
      });

      removeTypingIndicator();

      if (response.sessionId) {
        activeSessionId = response.sessionId;
      }
      if (response.safetyTriggered) {
        crisisAlertBanner.classList.remove('hidden');
      }

      appendBubble('assistant', response.reply, response.safetyTriggered);
      localTurns.push({ role: 'user', content: trimmed });
      localTurns.push({ role: 'assistant', content: response.reply });

      if (saveHistoryToggle.checked) {
        await loadSavedSessions();
      }
    } catch (err) {
      removeTypingIndicator();
      appendBubble('assistant', `Notice: ${err.message}`);
      window.Psyra.showToast(err.message, 'error');
    } finally {
      isSending = false;
      chatSendBtn.disabled = false;
      chatInput.focus();
    }
  }

  chatForm.addEventListener('submit', (e) => {
    e.preventDefault();
    sendMessage(chatInput.value);
  });

  chatInput.addEventListener('keydown', (e) => {
    if (e.key === 'Enter' && !e.shiftKey) {
      e.preventDefault();
      sendMessage(chatInput.value);
    }
  });

  chatInput.addEventListener('input', () => {
    chatInput.style.height = 'auto';
    chatInput.style.height = Math.min(chatInput.scrollHeight, 120) + 'px';
  });

  document.querySelectorAll('#suggestedPrompts .prompt-chip').forEach((chip) => {
    chip.addEventListener('click', () => {
      sendMessage(chip.textContent);
    });
  });

  newConversationBtn.addEventListener('click', async () => {
    activeSessionId = null;
    localTurns = [];
    crisisAlertBanner.classList.add('hidden');
    if (saveHistoryToggle.checked) {
      try {
        const created = await window.Psyra.apiFetch('/api/chat/new-session', {
          method: 'POST',
          body: JSON.stringify({ title: 'Wellness Conversation' })
        });
        activeSessionId = created.sessionId;
        await loadSavedSessions();
      } catch (err) {
        window.Psyra.showToast(err.message, 'error');
      }
    }
    addWelcomeGreeting();
    window.Psyra.showToast('Started a fresh conversation.');
  });

  clearChatBtn.addEventListener('click', async () => {
    if (activeSessionId && saveHistoryToggle.checked) {
      try {
        await window.Psyra.apiFetch(`/api/chat/sessions/${activeSessionId}`, { method: 'DELETE' });
      } catch (_) {}
      await loadSavedSessions();
    }
    activeSessionId = null;
    localTurns = [];
    crisisAlertBanner.classList.add('hidden');
    addWelcomeGreeting();
    window.Psyra.showToast('Conversation cleared.');
  });

  shareContextToggle.addEventListener('change', syncConsentPrefs);
  saveHistoryToggle.addEventListener('change', syncConsentPrefs);

  addWelcomeGreeting();
  await Promise.all([loadGrokStatus(), loadPreferences(), loadSavedSessions()]);
});
