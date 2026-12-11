import json
import os
import sys

def main():
    payload = json.loads(sys.stdin.read())
    prompt = payload.get("prompt", "")
    system_prompt = payload.get("systemPrompt", "")
    repo_id = payload.get("repoId") or os.environ.get("HF_GGUF_REPO", "Qwen/Qwen3-4B-GGUF")
    filename = payload.get("filename") or os.environ.get("HF_GGUF_FILE", "*Q4_K_M.gguf")

    from llama_cpp import Llama

    try:
        llm = Llama.from_pretrained(
            repo_id=repo_id,
            filename=filename,
            n_ctx=4096,
            verbose=False,
            local_files_only=True,
        )
    except Exception:
        llm = Llama.from_pretrained(
            repo_id=repo_id,
            filename=filename,
            n_ctx=4096,
            verbose=False,
        )

    messages = []
    if system_prompt:
        messages.append({"role": "system", "content": system_prompt})
    messages.append({"role": "user", "content": f"{prompt}\n\nRespond with valid JSON only. /no_think"})

    res = llm.create_chat_completion(
        messages=messages,
        temperature=0.3,
        max_tokens=2048,
        stream=True,
    )
    chunks = []
    for chunk in res:
        delta = chunk["choices"][0]["delta"].get("content")
        if delta:
            sys.stderr.write(delta)
            sys.stderr.flush()
            chunks.append(delta)
    sys.stderr.write("\n")
    raw = "".join(chunks)
    if "</think>" in raw:
        raw = raw.split("</think>", 1)[1]

    start = raw.find("{")
    end = raw.rfind("}")
    if start == -1 or end == -1 or end <= start:
        raise ValueError(f"No JSON object found in model output: {raw[:200]}")

    print(raw[start : end + 1])

if __name__ == "__main__":
    main()
