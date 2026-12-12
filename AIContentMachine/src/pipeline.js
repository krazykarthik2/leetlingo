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

const BUILDING_BLOCK_GUIDE = `
AVAILABLE INTERACTIVE APP BUILDING BLOCKS (use these to make problems & solutions interactive!):
1. "ARRAY_POINTERS": Animated L / M / R pointers over <= 7 array/string cells.
   Step schema: { "caption": string, "badge"?: string, "array": [..<=7], "leftIdx": int, "rightIdx": int, "midIdx"?: int|null, "activeIndices"?: [int], "stackItems"?: [..], "stackLabel"?: string }
2. "STACK_QUEUE": Live Stack / Queue / Heap / Seen tray with <= 6 items (and optional input array cursor).
   Step schema: { "caption": string, "badge"?: string, "stackItems": [..<=6], "stackLabel": "Stack"|"Queue"|"Heap"|"Seen", "array"?: [..<=7], "leftIdx"?: int }
3. "DP_GRID": 1D DP / rolling state array with <= 7 cells lighting up step by step.
   Step schema: { "caption": string, "badge"?: string, "dpValues": [..<=7], "activeIndex": int, "activeIndices"?: [int] }
4. "TREE_GRAPH": Tap-to-traverse graph/tree/linked-list nodes with <= 6 short labels.
   Step schema: { "caption": string, "badge"?: string, "nodes": [..<=6], "activeIndices": [int] }

VISUAL DECISION & INTERACTIVITY RULES:
- problemVisual (optional object OR null): Shown inside the main Reel feed card to explain the problem visually.
  - Decide whether THIS problem benefits from an interactive problem setup visual (e.g. pointer scan, tree/graph shape, bracket stack, DP table). Set null if text+I/O alone is cleaner.
  - Keep it super compact so the Reel NEVER overflows: 1..3 steps, caption <= 90 chars, array/dpValues <= 7, nodes/stackItems <= 6.
- solutionVisual (optional object OR null): Shown on the post-pseudocode Answer Visualization Screen BEFORE unlocking Python code!
  - Strongly encouraged whenever pointers, windows, stacks, queues, heaps, DP states, trees, or graphs explain how the optimal algorithm works step by step!
  - Construct 2..6 interactive steps where state ACTUALLY changes each step (leftIdx/rightIdx/midIdx/stackItems/dpValues/activeIndices change).
  - Include a helpful "interactivePrompt" (e.g., "Tap nodes in traversal order or step forward").
  - Set null ONLY if the answer is pure arithmetic/bit trick where step animation adds no insight.
`.trim();

async function planVisualStrategy(problem, route) {
  const systemPrompt =
    'You are the LeetLingo Pedagogical Planner. Decide whether problemVisual and solutionVisual should use interactive building blocks or null. Output JSON only.';
  const prompt = `Analyze this LeetCode problem and plan its interactive UI strategy using ONLY our 4 app primitives:
ARRAY_POINTERS, STACK_QUEUE, DP_GRID, TREE_GRAPH.

Return strictly JSON:
{
  "needsProblemVisual": boolean,
  "problemBlockType": "ARRAY_POINTERS" | "STACK_QUEUE" | "DP_GRID" | "TREE_GRAPH" | null,
  "needsSolutionVisual": boolean,
  "solutionBlockType": "ARRAY_POINTERS" | "STACK_QUEUE" | "DP_GRID" | "TREE_GRAPH" | null,
  "interactiveIdea": "1 sentence describing how user interaction / step trace clarifies the algorithm"
}

Problem:
Title: ${problem.title} (${problem.difficulty})
Topics: ${(problem.topics || []).join(', ')}
Statement: ${problem.statement.slice(0, 600)}
Sample: ${problem.exampleTestcases}`;

  try {
    return await generateJsonWithLlm(prompt, systemPrompt, {
      repoId: route.generatorRepo,
      filename: route.generatorFile,
      temperature: 0.2,
    });
  } catch {
    return null;
  }
}

async function generateReelFromProblem(problem, plan = null, critique = '', route) {
  const systemPrompt =
    'You are the LeetLingo Content Generator. Output strictly valid JSON matching the LeetLingo reel schema. Never use emojis. Respect all mobile character/item caps so reels never overflow.';

  const planHint = plan
    ? `\nPlanner recommendation (you may refine if needed):\n${JSON.stringify(plan, null, 2)}\n`
    : '';

  const prompt = `Convert this LeetCode problem into an interactive LeetLingo reel JSON object.
Required fields:
- id: "${problem.nextReelId}"
- title: "${problem.title}"
- category: "${process.env.CONTENT_FORMAT || 'algorithmic'}"
- difficulty: "${problem.difficulty}"
- topic: "${problem.topics[0] || 'Algorithms'}"
- statement: concise 1-2 sentence problem statement (MAX 220 chars)
- inputSample: concise sample input (MAX 75 chars)
- outputSample: concise sample output (MAX 40 chars)
- patternTag: 2-3 word pattern name
- options: array of 4 objects ({ id: "opt_1".."opt_4", title, description, isCorrect, explanation }), with EXACTLY ONE isCorrect: true
- pseudoKeywords: array of 5 short lowercase keywords
- pseudoHint: 1-sentence hint
- pythonSolution: clean Python 3 function (starting with def ...)
- leetCodeSlug: "${problem.leetCodeSlug}"
- problemVisual: { title, blockType, interactivePrompt, steps: [...] } OR null
- solutionVisual: { title, blockType, interactivePrompt, steps: [...] } OR null

${BUILDING_BLOCK_GUIDE}
${planHint}
Problem details:
${JSON.stringify(problem, null, 2)}
${critique ? `\nCRITICAL — Fix ALL issues from previous attempt:\n${critique}` : ''}`;

  return generateJsonWithLlm(prompt, systemPrompt, {
    repoId: route.generatorRepo,
    filename: route.generatorFile,
    temperature: critique ? 0.2 : 0.3,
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

  console.log('2. Planning interactive building-block visualization strategy...');
  const plan = await planVisualStrategy(problem, route);
  if (plan) {
    console.log(
      `   Plan: problemVisual=${plan.needsProblemVisual ? plan.problemBlockType : 'null'}, ` +
        `solutionVisual=${plan.needsSolutionVisual ? plan.solutionBlockType : 'null'}`
    );
  }

  let critique = '';
  let approvedReel = null;
  let bestCandidate = null;
  let bestScore = -1;

  for (let attempt = 1; attempt <= route.maxAttempts; attempt++) {
    console.log(`3. Generating reel (attempt ${attempt}/${route.maxAttempts})...`);
    let candidate;
    try {
      candidate = await generateReelFromProblem(problem, plan, critique, route);
      if (Array.isArray(candidate.patternTag)) {
        candidate.patternTag = candidate.patternTag[0] || 'Algorithms';
      }
      if (candidate.problemVisual === undefined) candidate.problemVisual = null;
      if (candidate.solutionVisual === undefined) candidate.solutionVisual = null;
    } catch (err) {
      critique = `Previous output was invalid JSON: ${err.message}`;
      console.log(`   JSON parse error: ${err.message}`);
      continue;
    }

    console.log('4. Judging algorithmic accuracy, visual interactivity & mobile fit...');
    const verdict = await judgeReelWithLlm(candidate, existingSlugs, route);
    console.log(`   Score: ${verdict.score}/100 | Approved: ${verdict.approved}`);

    if (verdict.score > bestScore) {
      bestScore = verdict.score;
      bestCandidate = candidate;
    }

    if (verdict.approved) {
      approvedReel = candidate;
      break;
    }
    critique = `${verdict.critique}\nPrevious candidate draft score was ${verdict.score}/100.`;
    console.log(`   Critique: ${verdict.critique}`);
  }

  if (!approvedReel) {
    const bestInfo = bestCandidate ? ` (best score: ${bestScore}/100)` : '';
    throw new Error(`Failed to pass judge after ${route.maxAttempts} attempts${bestInfo}.`);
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
    console.log(`5. Submitting ${approvedReel.id} to ${BACKEND_URL}/api/reels...`);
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
