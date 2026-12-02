export const FORMAT_ROUTES = {
  algorithmic: {
    tier: 'fast',
    generatorRepo: process.env.FAST_MODEL_REPO || 'Qwen/Qwen3-4B-GGUF',
    generatorFile: process.env.FAST_MODEL_FILE || '*Q4_K_M.gguf',
    judgeRepo: process.env.JUDGE_MODEL_REPO || 'Qwen/Qwen3-4B-GGUF',
    judgeFile: process.env.JUDGE_MODEL_FILE || '*Q4_K_M.gguf',
    maxAttempts: 3,
    minScore: 80,
  },
  spot_the_bug: {
    tier: 'strong',
    generatorRepo: process.env.STRONG_MODEL_REPO || 'Qwen/Qwen3-8B-GGUF',
    generatorFile: process.env.STRONG_MODEL_FILE || '*Q4_K_M.gguf',
    judgeRepo: process.env.JUDGE_MODEL_REPO || 'Qwen/Qwen3-4B-GGUF',
    judgeFile: process.env.JUDGE_MODEL_FILE || '*Q4_K_M.gguf',
    maxAttempts: 5,
    minScore: 85,
  },
  invariant_check: {
    tier: 'strong',
    generatorRepo: process.env.STRONG_MODEL_REPO || 'Qwen/Qwen3-8B-GGUF',
    generatorFile: process.env.STRONG_MODEL_FILE || '*Q4_K_M.gguf',
    judgeRepo: process.env.JUDGE_MODEL_REPO || 'Qwen/Qwen3-4B-GGUF',
    judgeFile: process.env.JUDGE_MODEL_FILE || '*Q4_K_M.gguf',
    maxAttempts: 5,
    minScore: 85,
  },
  complexity_tinder: {
    tier: 'fast',
    generatorRepo: process.env.FAST_MODEL_REPO || 'Qwen/Qwen3-4B-GGUF',
    generatorFile: process.env.FAST_MODEL_FILE || '*Q4_K_M.gguf',
    judgeRepo: process.env.JUDGE_MODEL_REPO || 'Qwen/Qwen3-4B-GGUF',
    judgeFile: process.env.JUDGE_MODEL_FILE || '*Q4_K_M.gguf',
    maxAttempts: 3,
    minScore: 80,
  },
};

export function getFormatRoute(format = 'algorithmic') {
  return FORMAT_ROUTES[format] || FORMAT_ROUTES.algorithmic;
}
