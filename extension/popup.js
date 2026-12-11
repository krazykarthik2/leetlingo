const problemTitleEl = document.getElementById('problem-title');
const problemDifficultyEl = document.getElementById('problem-difficulty');
const problemSlugEl = document.getElementById('problem-slug');
const userIdInput = document.getElementById('user-id');
const patternSelect = document.getElementById('pattern');
const apiUrlInput = document.getElementById('api-url');
const syncBtn = document.getElementById('sync-btn');
const statusMsg = document.getElementById('status-msg');

let currentProblem = null;

chrome.storage.local.get(['userId', 'apiUrl'], (data) => {
  if (data.userId) userIdInput.value = data.userId;
  if (data.apiUrl) apiUrlInput.value = data.apiUrl;
});

chrome.tabs.query({ active: true, currentWindow: true }, (tabs) => {
  const tab = tabs[0];
  if (!tab || !tab.id) return;

  chrome.tabs.sendMessage(tab.id, { type: 'GET_PROBLEM_INFO' }, (response) => {
    if (chrome.runtime.lastError || !response || !response.problemSlug) {
      return;
    }
    currentProblem = response;
    problemTitleEl.textContent = response.problemTitle;
    problemDifficultyEl.textContent = response.difficulty.toUpperCase();
    problemSlugEl.textContent = response.problemSlug;
  });
});

syncBtn.addEventListener('click', async () => {
  const userId = userIdInput.value.trim();
  const apiUrl = apiUrlInput.value.trim().replace(/\/$/, '');
  const pattern = patternSelect.value;

  if (!userId) {
    statusMsg.textContent = 'Enter your user handle first.';
    statusMsg.className = 'status error';
    return;
  }

  if (!currentProblem || !currentProblem.problemSlug) {
    statusMsg.textContent = 'Navigate to a LeetCode problem page first.';
    statusMsg.className = 'status error';
    return;
  }

  chrome.storage.local.set({ userId, apiUrl });
  syncBtn.disabled = true;
  statusMsg.textContent = 'Syncing...';
  statusMsg.className = 'status';

  try {
    const res = await fetch(`${apiUrl}/api/submissions`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        userId,
        problemSlug: currentProblem.problemSlug,
        problemTitle: currentProblem.problemTitle,
        difficulty: currentProblem.difficulty,
        pattern,
        source: 'extension',
      }),
    });

    if (!res.ok) {
      const errData = await res.json().catch(() => ({}));
      throw new Error(errData.error || `HTTP ${res.status}`);
    }

    statusMsg.textContent = 'Synced (+25 XP)';
    statusMsg.className = 'status success';
  } catch (err) {
    statusMsg.textContent = `Sync failed: ${err.message}`;
    statusMsg.className = 'status error';
  } finally {
    syncBtn.disabled = false;
  }
});
