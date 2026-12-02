import { generateJsonWithLlm } from './llm.js';

const EMOJI_REGEX = /\p{Extended_Pictographic}/u;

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

  if (EMOJI_REGEX.test(JSON.stringify(reel))) {
    errors.push('Output contains emojis, which are forbidden');
  }

  return errors;
}

export async function judgeReelWithLlm(reel, existingSlugs = new Set()) {
  const schemaErrors = validateReelSchema(reel, existingSlugs);
  if (schemaErrors.length > 0) {
    return {
      approved: false,
      score: 0,
      critique: `Schema validation failed: ${schemaErrors.join('; ')}`,
    };
  }

  const systemPrompt =
    'You are a strict Algorithms & Data Structures technical judge. Return JSON only: { "approved": boolean, "score": number, "critique": string }.';

  const prompt = `Evaluate this LeetLingo reel JSON for algorithmic accuracy, Big-O correctness, and Python solution validity.
Approve (approved: true, score >= 80) only if the optimal option is truly optimal, distractors are plausible, and pythonSolution is valid Python 3.

Reel JSON:
${JSON.stringify(reel, null, 2)}`;

  let verdict = await generateJsonWithLlm(prompt, systemPrompt);
  if (verdict.approved === undefined && verdict.score === undefined) {
    verdict = await generateJsonWithLlm(prompt, systemPrompt);
  }
  if (verdict.approved === undefined && verdict.score === undefined) {
    return {
      approved: false,
      score: 0,
      critique: 'LLM judge returned an empty verdict; cannot approve unjudged content.',
    };
  }
  return {
    approved: Boolean(verdict.approved) && Number(verdict.score || 0) >= 80,
    score: Number(verdict.score || 0),
    critique: String(verdict.critique || ''),
  };
}
