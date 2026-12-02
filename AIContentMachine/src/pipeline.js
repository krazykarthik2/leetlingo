import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { scrapeRandomUnseenProblem, loadExistingReels, REELS_PATH } from './scrape.js';
import { generateJsonWithLlm } from './llm.js';
import { judgeReelWithLlm } from './judge.js';
import { getFormatRoute } from './modelRouter.js';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const OUTPUT_PATH = path.resolve(__dirname, '../output/generated_reels.json');
const BACKEND_URL = (process.env.BACKEND_URL || 'https://leetlingo.onrender.com').replace(/\/$/, '');
const MAX_ATTEMPTS = 3;

async function generateReelFromProblem(problem, critique = '', route) {
  const systemPrompt =
    'You are the LeetLingo Content Generator. Output strictly valid JSON matching the LeetLingo reel schema. Never use emojis.';

  const prompt = `Convert this LeetCode problem into a LeetLingo reel JSON object.
Required fields:
- id: "${problem.nextReelId}"
- title: "${problem.title}"
- category: "${process.env.CONTENT_FORMAT || 'algorithmic'}"
- difficulty: "${problem.difficulty}"
- topic: "${problem.topics[0] || 'Algorithms'}"
- statement: concise 1-2 sentence problem statement
- inputSample: concise sample input
- outputSample: concise sample output
- patternTag: 2-3 word pattern name
- options: array of 4 objects ({ id: "opt_1".."opt_4", title, description, isCorrect, explanation }), with EXACTLY ONE isCorrect: true
- pseudoKeywords: array of 5 short keywords
- pseudoHint: 1-sentence hint
- pythonSolution: clean Python 3 function
- leetCodeSlug: "${problem.leetCodeSlug}"

Problem details:
${JSON.stringify(problem, null, 2)}
${critique ? `\nFix these issues from the previous attempt:\n${critique}` : ''}`;

  return generateJsonWithLlm(prompt, systemPrompt, {
    repoId: route.generatorRepo,
    filename: route.generatorFile,
  });
}

async function runConceptOrWeakness(contentType, route, submitToBackend) {
  const isConcept = contentType === 'concept';
  const endpoint = isConcept ? '/api/concepts' : '/api/weaknesses';
  const systemPrompt =
    'You are the LeetLingo Content Generator. Output strictly valid JSON. Never use emojis.';
  const prompt = isConcept
    ? `Generate 1 Ascend Concept JSON object with fields: id (e.g. "concept_101"), name, topic, tagline, coreIdea, whenToUse (array of 3 strings), prerequisites (array of 2 strings), practiceReelIds (array of reel ids).`
    : `Generate 1 Reflect WeaknessProfile JSON object with fields: summary (1 sentence), topics (array of 3 objects with: name, masteryScore (0-100), attempted, won, isBiggestBleed (boolean)).`;

  console.log(`Generating ${contentType} with ${route.generatorRepo}...`);
  const data = await generateJsonWithLlm(prompt, systemPrompt, {
    repoId: route.generatorRepo,
    filename: route.generatorFile,
  });

  if (submitToBackend) {
    console.log(`Submitting ${contentType} to ${BACKEND_URL}${endpoint}...`);
    const res = await fetch(`${BACKEND_URL}${endpoint}`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(data),
    });
    if (!res.ok) throw new Error(`Backend submit failed (${res.status})`);
    console.log(`Submitted ${contentType} to backend successfully.`);
  } else {
    console.log(JSON.stringify(data, null, 2));
  }
}

async function run() {
  const applyToReels = process.argv.includes('--apply');
  const submitToBackend = process.argv.includes('--submit');
  const contentType = process.env.CONTENT_TYPE || 'reel';
  const format = process.env.CONTENT_FORMAT || 'algorithmic';
  const route = getFormatRoute(format);

  if (contentType === 'concept' || contentType === 'weakness') {
    await runConceptOrWeakness(contentType, route, submitToBackend);
    return;
  }
  const existing = loadExistingReels();
  const existingSlugs = new Set(existing.map((r) => r.leetCodeSlug).filter(Boolean));

  console.log(`Format: ${format} | Tier: ${route.tier} | Generator: ${route.generatorRepo}`);
  console.log('1. Scraping random unseen LeetCode problem...');
  const problem = await scrapeRandomUnseenProblem();
  console.log(`   Picked: #${problem.questionId} ${problem.title} (${problem.leetCodeSlug})`);

  let critique = '';
  let approvedReel = null;

  for (let attempt = 1; attempt <= route.maxAttempts; attempt++) {
    console.log(`2. Generating reel (attempt ${attempt}/${route.maxAttempts})...`);
    let candidate;
    try {
      candidate = await generateReelFromProblem(problem, critique, route);
      if (Array.isArray(candidate.patternTag)) {
        candidate.patternTag = candidate.patternTag[0] || 'Algorithms';
      }
    } catch (err) {
      critique = `Previous output was invalid JSON: ${err.message}`;
      console.log(`   JSON parse error: ${err.message}`);
      continue;
    }

    console.log('3. Judging reel with ministral-3:3b...');
    const verdict = await judgeReelWithLlm(candidate, existingSlugs);
    console.log(`   Score: ${verdict.score}/100 | Approved: ${verdict.approved}`);

    if (verdict.approved) {
      approvedReel = candidate;
      break;
    }
    critique = verdict.critique;
    console.log(`   Critique: ${critique}`);
  }

  if (!approvedReel) {
    throw new Error(`Failed to pass judge after ${MAX_ATTEMPTS} attempts.`);
  }

  fs.mkdirSync(path.dirname(OUTPUT_PATH), { recursive: true });
  const saved = fs.existsSync(OUTPUT_PATH) ? JSON.parse(fs.readFileSync(OUTPUT_PATH, 'utf8')) : [];
  saved.push(approvedReel);
  fs.writeFileSync(OUTPUT_PATH, JSON.stringify(saved, null, 2));
  console.log(`Saved approved reel to ${OUTPUT_PATH}`);

  if (applyToReels) {
    existing.push(approvedReel);
    fs.writeFileSync(REELS_PATH, JSON.stringify(existing, null, 2));
    console.log(`Appended ${approvedReel.id} to ${REELS_PATH}`);
  }

  if (submitToBackend) {
    console.log(`4. Submitting ${approvedReel.id} to ${BACKEND_URL}/api/reels...`);
    const res = await fetch(`${BACKEND_URL}/api/reels`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(approvedReel),
    });
    if (!res.ok) {
      const errText = await res.text().catch(() => '');
      throw new Error(`Backend submit failed (${res.status}): ${errText}`);
    }
    console.log(`Submitted ${approvedReel.id} to backend successfully.`);
  }
}

run().catch((err) => {
  console.error('Pipeline error:', err.message);
  process.exit(1);
});
