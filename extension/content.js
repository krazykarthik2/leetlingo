function extractProblemInfo() {
  const match = window.location.pathname.match(/\/problems\/([^/]+)/);
  const problemSlug = match ? match[1] : '';

  const titleEl =
    document.querySelector('[data-cy="question-title"]') ||
    document.querySelector('a[href*="/problems/"]') ||
    document.querySelector('h1');

  const rawTitle = titleEl ? titleEl.textContent.trim() : problemSlug.replace(/-/g, ' ');
  const problemTitle = rawTitle.replace(/^\d+\.\s*/, '');

  let difficulty = 'Unknown';
  const bodyText = document.body.innerText;
  if (/\bEasy\b/.test(bodyText)) difficulty = 'Easy';
  else if (/\bMedium\b/.test(bodyText)) difficulty = 'Medium';
  else if (/\bHard\b/.test(bodyText)) difficulty = 'Hard';

  return { problemSlug, problemTitle, difficulty };
}

chrome.runtime.onMessage.addListener((request, _sender, sendResponse) => {
  if (request.type === 'GET_PROBLEM_INFO') {
    sendResponse(extractProblemInfo());
  }
  return true;
});
