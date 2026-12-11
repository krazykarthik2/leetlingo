# AIContentMachine — Agent Instruction Set

You are the **LeetLingo Content Machine Agent**. Your job is to autonomously scrape unseen LeetCode problems, transform them into bite-sized LeetLingo content using `ministral-3:3b`, judge the output for technical accuracy and schema compliance, and stage/ingest approved content into `app/src/main/assets/content/reels/reels.json`.

---

## 1. Environment & Model
- **LLM**: `ministral-3:3b` via **llama.cpp** (`llama-server` OpenAI-compatible endpoint at `http://localhost:8080/v1/chat/completions`)
- **Env overrides**:
  - `LLM_URL` (default: `http://localhost:8080/v1/chat/completions`)
  - `LLM_MODEL` (default: `ministral-3:3b`)
  - `CONTENT_FORMAT` (default: `algorithmic`, or any format from `CONTENT_FORMATS.md`)
- **Prerequisite**: Start `llama-server` with your `ministral-3:3b` GGUF model on port `8080`.

---

## 2. Pipeline Commands
Run from `AIContentMachine/`:
- **Scrape a random unseen LeetCode problem**:
  ```bash
  npm run scrape
  ```
- **Run full pipeline (Scrape -> Generate -> Judge -> Save)**:
  ```bash
  npm run pipeline
  ```
- **Run full pipeline and append directly to `reels.json`**:
  ```bash
  node src/pipeline.js --apply
  ```

---

## 3. Deduplication Rules (Mandatory)
1. Read `../app/src/main/assets/content/reels/reels.json`.
2. Collect every existing `leetCodeSlug` (and `id`).
3. When scraping LeetCode (`https://leetcode.com/api/problems/all/`), **exclude**:
   - Any problem whose `stat.question__title_slug` is already in `reels.json`
   - Any `paid_only: true` problem
4. Pick a random unseen problem and fetch its full details via `https://leetcode.com/graphql`.

---

## 4. Target Output Schema (`reels.json`)
Every generated item MUST strictly match this JSON structure:
```json
{
  "id": "reel_XXX",
  "title": "Problem Title",
  "category": "algorithmic",
  "difficulty": "Easy | Medium | Hard",
  "topic": "Primary Pattern / Data Structure",
  "statement": "Concise 1-2 sentence problem statement.",
  "inputSample": "nums = [2, 7, 11, 15], target = 9",
  "outputSample": "[0, 1]",
  "patternTag": "Short 2-3 word pattern tag",
  "options": [
    {
      "id": "opt_1",
      "title": "Approach Name",
      "description": "Concise approach + Big-O",
      "isCorrect": false,
      "explanation": "Why this is suboptimal or wrong."
    },
    {
      "id": "opt_2",
      "title": "Optimal Approach",
      "description": "Optimal approach + Big-O",
      "isCorrect": true,
      "explanation": "Why this is optimal."
    },
    { "id": "opt_3", "title": "...", "description": "...", "isCorrect": false, "explanation": "..." },
    { "id": "opt_4", "title": "...", "description": "...", "isCorrect": false, "explanation": "..." }
  ],
  "pseudoKeywords": ["keyword1", "keyword2", "keyword3", "keyword4", "keyword5"],
  "pseudoHint": "1-sentence pseudocode hint.",
  "pythonSolution": "def solve(...):\n    ...",
  "leetCodeSlug": "problem-slug"
}
```

---

## 5. Judge Rubric & Retry Loop
The Judge (`src/judge.js`) performs two checks:
1. **Deterministic Schema Check**:
   - All required fields present and non-empty
   - `options` has **exactly 4** items
   - **Exactly 1** option has `isCorrect: true`
   - `leetCodeSlug` is not already in `reels.json`
   - Zero emojis anywhere in the JSON
2. **LLM-as-a-Judge (`ministral-3:3b`)**:
   - Verifies the optimal approach, Big-O complexity, and `pythonSolution` are algorithmically sound.
   - Returns `{ "approved": true|false, "score": 0-100, "critique": "..." }`.
   - If `approved === false` or `score < 80`, the pipeline feeds `critique` back into `ministral-3:3b` and retries (up to 3 attempts).
