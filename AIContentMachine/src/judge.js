import { generateJsonWithLlm } from './llm.js';

const EMOJI_REGEX = /\p{Extended_Pictographic}/u;
const VALID_BLOCK_TYPES = new Set(['ARRAY_POINTERS', 'STACK_QUEUE', 'DP_GRID', 'TREE_GRAPH']);

function validateVisualSpec(spec, kind, errors) {
  if (spec === null || spec === undefined) return;
  if (typeof spec !== 'object' || Array.isArray(spec)) {
    errors.push(`${kind} must be an object or null`);
    return;
  }

  const isProblem = kind === 'problemVisual';
  const maxSteps = isProblem ? 2 : 4;
  const minSteps = isProblem ? 1 : 2;
  const maxCaptionLen = isProblem ? 68 : 88;

  if (!spec.title || typeof spec.title !== 'string') {
    errors.push(`${kind}.title must be a non-empty string`);
  }
  if (typeof spec.interactivePrompt === 'string' && spec.interactivePrompt.length > 60) {
    errors.push(`${kind}.interactivePrompt too long (${spec.interactivePrompt.length} > 60 chars)`);
  }
  if (!VALID_BLOCK_TYPES.has(spec.blockType)) {
    errors.push(`${kind}.blockType must be one of ${Array.from(VALID_BLOCK_TYPES).join(', ')}`);
  }
  if (!Array.isArray(spec.steps) || spec.steps.length < minSteps || spec.steps.length > maxSteps) {
    errors.push(`${kind}.steps must have ${minSteps}..${maxSteps} steps`);
    return;
  }

  const stateFingerprints = new Set();

  spec.steps.forEach((step, idx) => {
    if (!step || typeof step !== 'object') {
      errors.push(`${kind}.steps[${idx}] must be an object`);
      return;
    }
    if (!step.caption || typeof step.caption !== 'string' || !step.caption.trim()) {
      errors.push(`${kind}.steps[${idx}].caption is required`);
    } else if (step.caption.length > maxCaptionLen) {
      errors.push(`${kind}.steps[${idx}].caption exceeds ${maxCaptionLen} chars (must fit cleanly on phone without scrolling)`);
    }

    const arr = Array.isArray(step.array) ? step.array : [];
    const nodes = Array.isArray(step.nodes) ? step.nodes : [];
    const stackItems = Array.isArray(step.stackItems) ? step.stackItems : [];
    const dpValues = Array.isArray(step.dpValues) ? step.dpValues : [];
    const activeIndices = Array.isArray(step.activeIndices) ? step.activeIndices : [];

    if (arr.length > 6) errors.push(`${kind}.steps[${idx}].array max 6 items so cells fit on one phone row (found ${arr.length})`);
    if (nodes.length > 5) errors.push(`${kind}.steps[${idx}].nodes max 5 items so nodes fit on phone (found ${nodes.length})`);
    if (stackItems.length > 5) errors.push(`${kind}.steps[${idx}].stackItems max 5 items (found ${stackItems.length})`);
    if (dpValues.length > 6) errors.push(`${kind}.steps[${idx}].dpValues max 6 items (found ${dpValues.length})`);

    if (spec.blockType === 'ARRAY_POINTERS') {
      if (arr.length < 2) {
        errors.push(`${kind}.steps[${idx}] ARRAY_POINTERS requires array with >= 2 elements`);
      } else {
        const l = Number(step.leftIdx ?? 0);
        const r = Number(step.rightIdx ?? arr.length - 1);
        if (!Number.isInteger(l) || l < 0 || l >= arr.length) {
          errors.push(`${kind}.steps[${idx}].leftIdx (${l}) out of bounds 0..${arr.length - 1}`);
        }
        if (!Number.isInteger(r) || r < 0 || r >= arr.length) {
          errors.push(`${kind}.steps[${idx}].rightIdx (${r}) out of bounds 0..${arr.length - 1}`);
        }
        if (step.midIdx !== null && step.midIdx !== undefined) {
          const m = Number(step.midIdx);
          if (!Number.isInteger(m) || m < 0 || m >= arr.length) {
            errors.push(`${kind}.steps[${idx}].midIdx (${m}) out of bounds 0..${arr.length - 1}`);
          }
        }
      }
    } else if (spec.blockType === 'TREE_GRAPH') {
      if (nodes.length < 2) {
        errors.push(`${kind}.steps[${idx}] TREE_GRAPH requires nodes with >= 2 labels`);
      } else {
        for (const a of activeIndices) {
          if (!Number.isInteger(a) || a < 0 || a >= nodes.length) {
            errors.push(`${kind}.steps[${idx}].activeIndices (${a}) out of bounds 0..${nodes.length - 1}`);
          }
        }
      }
    } else if (spec.blockType === 'DP_GRID') {
      if (dpValues.length < 2) {
        errors.push(`${kind}.steps[${idx}] DP_GRID requires dpValues with >= 2 cells`);
      } else {
        const ai = Number(step.activeIndex ?? 0);
        if (!Number.isInteger(ai) || ai < 0 || ai >= dpValues.length) {
          errors.push(`${kind}.steps[${idx}].activeIndex (${ai}) out of bounds 0..${dpValues.length - 1}`);
        }
      }
    } else if (spec.blockType === 'STACK_QUEUE') {
      if (!Array.isArray(step.stackItems)) {
        errors.push(`${kind}.steps[${idx}] STACK_QUEUE requires stackItems array`);
      }
    }

    stateFingerprints.add(
      JSON.stringify({
        arr,
        l: step.leftIdx ?? null,
        r: step.rightIdx ?? null,
        m: step.midIdx ?? null,
        nodes,
        act: activeIndices,
        stk: stackItems,
        dp: dpValues,
        ai: step.activeIndex ?? null,
      })
    );
  });

  if (spec.steps.length >= 2 && stateFingerprints.size < 2) {
    errors.push(
      `${kind} has ${spec.steps.length} steps but visual state never changes across steps; animate pointers/stack/dp/nodes.`
    );
  }
}

export function validateReelSchema(reel, existingSlugs = new Set()) {
  const errors = [];
  const required = [
    'id',
    'title',
    'category',
    'difficulty',
    'topic',
    'statement',
    'inputSample',
    'outputSample',
    'patternTag',
    'pseudoHint',
    'pythonSolution',
    'leetCodeSlug',
  ];

  for (const key of required) {
    if (!reel[key] || typeof reel[key] !== 'string' || !reel[key].trim()) {
      errors.push(`Missing or empty string field: ${key}`);
    }
  }

  if (typeof reel.statement === 'string' && reel.statement.length > 135) {
    errors.push(`statement too long (${reel.statement.length} chars, max 135 so phone reel fits without scrolling)`);
  }
  if (typeof reel.inputSample === 'string' && reel.inputSample.length > 50) {
    errors.push(`inputSample too long (${reel.inputSample.length} chars, max 50)`);
  }
  if (typeof reel.outputSample === 'string' && reel.outputSample.length > 28) {
    errors.push(`outputSample too long (${reel.outputSample.length} chars, max 28)`);
  }

  if (existingSlugs.has(reel.leetCodeSlug)) {
    errors.push(`Duplicate leetCodeSlug: ${reel.leetCodeSlug}`);
  }

  if (!Array.isArray(reel.options) || reel.options.length !== 4) {
    errors.push('options must be an array of exactly 4 items');
  } else {
    const correctCount = reel.options.filter((o) => o && o.isCorrect === true).length;
    if (correctCount !== 1) {
      errors.push(`Exactly 1 option must have isCorrect: true (found ${correctCount})`);
    }
    for (const opt of reel.options) {
      if (!opt?.id || !opt?.title || !opt?.description || !opt?.explanation) {
        errors.push(`Option ${opt?.id || 'unknown'} is missing required fields`);
      }
    }
  }

  if (!Array.isArray(reel.pseudoKeywords) || reel.pseudoKeywords.length < 3) {
    errors.push('pseudoKeywords must be an array of at least 3 keywords');
  }

  if (typeof reel.pythonSolution === 'string') {
    if (!reel.pythonSolution.includes('def ')) {
      errors.push('pythonSolution must contain a valid Python def signature');
    }
    if (/\bTODO\b|\bpass\s*$|\.\.\./m.test(reel.pythonSolution)) {
      errors.push('pythonSolution contains placeholder code (TODO/pass/...)');
    }
  }

  validateVisualSpec(reel.problemVisual, 'problemVisual', errors);
  validateVisualSpec(reel.solutionVisual, 'solutionVisual', errors);

  if (EMOJI_REGEX.test(JSON.stringify(reel))) {
    errors.push('Output contains emojis, which are forbidden');
  }

  return errors;
}

export async function judgeReelWithLlm(reel, existingSlugs = new Set(), route = {}) {
  const minScore = Number(route.minScore || 80);
  const schemaErrors = validateReelSchema(reel, existingSlugs);
  if (schemaErrors.length > 0) {
    return {
      approved: false,
      score: 0,
      critique: `Schema/phone-fit validation failed: ${schemaErrors.join('; ')}`,
    };
  }

  const systemPrompt =
    'You are a strict Algorithms, Python, and Concise Mobile Visualization judge. Return JSON only: { "approved": boolean, "score": number, "critique": string }.';

  const prompt = `Evaluate this LeetLingo reel JSON on 3 criteria:
1. Algorithmic Accuracy & Big-O: Is the single isCorrect option optimal and accurate? Are distractors plausible? Is pythonSolution clean valid Python 3?
2. Visual Interactivity Decision (problemVisual & solutionVisual):
   - Our app renders 4 interactive building blocks: ARRAY_POINTERS, STACK_QUEUE, DP_GRID, TREE_GRAPH.
   - If the problem involves pointers, sliding windows, binary search, stacks/queues/heaps, DP, trees, or graphs, did the agent craft concise, interactive multi-step building blocks?
   - Are step indices, values, and captions 100% faithful to the algorithm trace?
3. Zero-Scroll Phone Fit ("less matter"): Is statement ultra-punchy (<=135 chars), inputs compact (<=6 cells / <=5 nodes), and captions concise?

Approve (approved: true, score >= ${minScore}) ONLY if algorithmic logic, Python code, conciseness, AND interactive visual trace are accurate. Deduct 15-25 points if text is bloated or if a visualizable problem needlessly skipped solutionVisual.

Reel JSON:
${JSON.stringify(reel, null, 2)}`;

  const modelConfig = {
    repoId: route.judgeRepo,
    filename: route.judgeFile,
    temperature: 0.15,
  };

  let verdict = await generateJsonWithLlm(prompt, systemPrompt, modelConfig);
  if (verdict.approved === undefined && verdict.score === undefined) {
    verdict = await generateJsonWithLlm(prompt, systemPrompt, modelConfig);
  }
  if (verdict.approved === undefined && verdict.score === undefined) {
    return {
      approved: false,
      score: 0,
      critique: 'LLM judge returned an empty verdict; cannot approve unjudged content.',
    };
  }
  return {
    approved: Boolean(verdict.approved) && Number(verdict.score || 0) >= minScore,
    score: Number(verdict.score || 0),
    critique: String(verdict.critique || ''),
  };
}
