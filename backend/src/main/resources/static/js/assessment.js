/**
 * 5-question step-by-step emotional assessment wizard.
 */
document.addEventListener('DOMContentLoaded', async () => {
  const status = await window.Psyra.requireAuth();
  if (!status) return;

  window.Psyra.renderAppNavbar('assessment');
  window.Psyra.renderFooter();
  window.PsyraMascot.render('assessmentMascot', { size: 72, mood: 'calm' });

  let questions = [];
  let currentIndex = 0;
  const selections = {}; // { 1: 'A', ... }

  const errorBox = document.getElementById('assessmentError');
  const progressText = document.getElementById('progressText');
  const progressPercent = document.getElementById('progressPercent');
  const progressFill = document.getElementById('progressFill');
  const questionTitle = document.getElementById('questionTitle');
  const optionsList = document.getElementById('optionsList');
  const prevBtn = document.getElementById('prevBtn');
  const nextBtn = document.getElementById('nextBtn');
  const submitBtn = document.getElementById('submitBtn');

  function showError(msg) {
    errorBox.textContent = msg;
    errorBox.classList.remove('hidden');
  }

  function clearError() {
    errorBox.classList.add('hidden');
    errorBox.textContent = '';
  }

  function renderQuestion() {
    clearError();
    const q = questions[currentIndex];
    if (!q) return;

    const total = questions.length;
    const pct = Math.round(((currentIndex + 1) / total) * 100);
    progressText.textContent = `Question ${currentIndex + 1} of ${total}`;
    progressPercent.textContent = `${pct}%`;
    progressFill.style.width = `${pct}%`;

    questionTitle.textContent = `${q.questionNumber}. ${q.questionText}`;
    const chosen = selections[q.questionNumber];

    optionsList.innerHTML = q.options
      .map((opt) => {
        const isSelected = chosen === opt.code;
        return `
          <button type="button" class="option-card ${isSelected ? 'selected' : ''}" data-option="${window.Psyra.escapeHtml(opt.code)}">
            <span class="option-letter">${window.Psyra.escapeHtml(opt.code)}</span>
            <span style="text-align:left; font-weight:500;">${window.Psyra.escapeHtml(opt.label)}</span>
          </button>
        `;
      })
      .join('');

    optionsList.querySelectorAll('.option-card').forEach((card) => {
      card.addEventListener('click', () => {
        selections[q.questionNumber] = card.getAttribute('data-option');
        renderQuestion();
      });
    });

    prevBtn.disabled = currentIndex === 0;
    const isLast = currentIndex === total - 1;
    nextBtn.classList.toggle('hidden', isLast);
    submitBtn.classList.toggle('hidden', !isLast);
  }

  prevBtn.addEventListener('click', () => {
    if (currentIndex > 0) {
      currentIndex--;
      renderQuestion();
    }
  });

  nextBtn.addEventListener('click', () => {
    const q = questions[currentIndex];
    if (!selections[q.questionNumber]) {
      showError('Please choose an option before moving to the next question.');
      return;
    }
    if (currentIndex < questions.length - 1) {
      currentIndex++;
      renderQuestion();
    }
  });

  submitBtn.addEventListener('click', async () => {
    const q = questions[currentIndex];
    if (!selections[q.questionNumber]) {
      showError('Please select an answer for the final question before submitting.');
      return;
    }

    const answers = questions.map((item) => ({
      questionNumber: item.questionNumber,
      selectedOption: selections[item.questionNumber]
    }));

    submitBtn.disabled = true;
    submitBtn.textContent = 'Saving Check-In...';

    try {
      await window.Psyra.apiFetch('/api/assessments', {
        method: 'POST',
        body: JSON.stringify({ answers })
      });
      window.Psyra.showToast('Emotional check-in saved!');
      window.location.href = '/dashboard.html';
    } catch (err) {
      showError(err.message);
      submitBtn.disabled = false;
      submitBtn.textContent = 'Submit Assessment';
    }
  });

  try {
    questions = await window.Psyra.apiFetch('/api/assessments/questions');
    renderQuestion();
  } catch (err) {
    showError(err.message);
  }
});
