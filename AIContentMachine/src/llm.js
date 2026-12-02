const OLLAMA_URL = (process.env.OLLAMA_URL || 'http://localhost:11434').replace(/\/$/, '');
const OLLAMA_MODEL = process.env.OLLAMA_MODEL || 'ministral-3:3b';

export async function generateJsonWithLlm(prompt, systemPrompt = '') {
  const res = await fetch(`${OLLAMA_URL}/api/generate`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({
      model: OLLAMA_MODEL,
      system: systemPrompt,
      prompt,
      format: 'json',
      stream: false,
      options: {
        temperature: 0.3,
      },
    }),
  });

  if (!res.ok) {
    const body = await res.text().catch(() => '');
    throw new Error(`Ollama error (${res.status}) for model ${OLLAMA_MODEL}: ${body}`);
  }

  const data = await res.json();
  return JSON.parse(data.response);
}
