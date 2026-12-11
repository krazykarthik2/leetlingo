import { spawnSync } from 'node:child_process';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const PY_SCRIPT = path.resolve(__dirname, 'llm_hf.py');

export async function generateJsonWithLlm(prompt, systemPrompt = '', modelConfig = {}) {
  const result = spawnSync(
    'uv',
    ['run', '--with', 'llama-cpp-python', '--with', 'huggingface_hub', 'python', PY_SCRIPT],
    {
      input: JSON.stringify({
        prompt,
        systemPrompt,
        repoId: modelConfig.repoId,
        filename: modelConfig.filename,
      }),
      encoding: 'utf8',
      stdio: ['pipe', 'pipe', 'inherit'],
      maxBuffer: 10 * 1024 * 1024,
    }
  );

  if (result.error) {
    throw new Error(`Failed to run uv: ${result.error.message}`);
  }
  if (result.status !== 0) {
    throw new Error(`uv exited with ${result.status}: ${result.stderr || ''}`);
  }

  return JSON.parse((result.stdout || '').trim());
}
