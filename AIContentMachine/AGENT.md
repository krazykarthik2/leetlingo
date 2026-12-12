# AIContentMachine — Agent Instruction Set

You are the **LeetLingo Content Machine Agent**. Your job is to autonomously scrape unseen LeetCode problems, transform them into ultra-concise, zero-scroll mobile LeetLingo reels, judge algorithmic accuracy + visual interactivity + single-screen phone fit, and stage/ingest approved content into `app/src/main/assets/content/reels/reels.json`.

---

## 1. Interactive Building Blocks Available in the App
Construct optional interactive visualizations using LeetLingo's 4 UI primitives (`VisualizerPrimitives.kt`):

1. **`ARRAY_POINTERS`**: Animated `L` / `M` / `R` pointers over array/string cells (max **6** cells so all fit horizontally on any phone with zero scroll).
   - Step fields: `caption`, `badge`?, `array` (<= 6), `leftIdx`, `rightIdx`, `midIdx`?, `stackItems`? (<= 5), `stackLabel`?.
2. **`STACK_QUEUE`**: Live Stack / Queue / Heap / Seen tray (max **5** items).
   - Step fields: `caption`, `badge`?, `stackItems` (<= 5), `stackLabel` (`"Stack"`, `"Queue"`, `"Heap"`, `"Seen"`), `array`? (<= 6), `leftIdx`?.
3. **`DP_GRID`**: 1D Dynamic Programming table cells lighting up sequentially (max **6** cells).
   - Step fields: `caption`, `badge`?, `dpValues` (<= 6), `activeIndex`.
4. **`TREE_GRAPH`**: Tap-to-explore node canvas (max **5** short-label nodes).
   - Step fields: `caption`, `badge`?, `nodes` (<= 5), `activeIndices`.

### Decision & Phone-Fit Rules (Zero Scroll, Zero Overflow)
Every Reel MUST fit cleanly on one phone screen with **no internal scrolling**:
- **`statement`**: **max 135 chars** (1 punchy sentence).
- **`inputSample`**: **max 50 chars**.
- **`outputSample`**: **max 28 chars**.
- **`problemVisual`** (optional, on main Reel card):
  - Include ONLY when a tiny visual clarifies the problem immediately (1–2 steps, `caption <= 68` chars, `array/dpValues <= 6`, `nodes/stackItems <= 5`). Set `null` otherwise.
- **`solutionVisual`** (optional, after pseudocode verification before code):
  - Include whenever pointers, windows, stacks/queues, DP, trees, or graphs explain how the answer works (`2–4` interactive steps, `caption <= 88` chars, `array/dpValues <= 6`, `nodes/stackItems <= 5`).
  - Set `null` when pure math/bit logic needs no animation.
- **Interactivity rule**: Multi-step visuals MUST change pointers/stack/dp/active nodes across steps and include a brief `interactivePrompt` (<= 55 chars).

---

## 2. Pipeline Commands
Run from `AIContentMachine/`:
- `npm run scrape` — Scrape a random unseen LeetCode problem
- `npm run pipeline` — Run Planner -> Generator -> Judge/Critic -> Retry loop
- `node src/pipeline.js --apply` — Append approved reel into `reels.json`
- `node src/pipeline.js --apply --submit` — Append locally AND submit to backend `/api/reels`
