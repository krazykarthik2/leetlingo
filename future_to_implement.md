# LeetLingo — Future To Implement

Core philosophy: **Serious tone, earned dopamine (effort -> struggle -> breakthrough), zero clutter (1 primary chunky button per screen).**

---

## 1. Level 2 — Code-Editor Finesse (Keep the Hardship, Kill Thumb Pain)
- **Hand-Typed Pseudo-Code (No Word-Bank Blocks)**: Keep free-text typing so the user thinks and earns the dopamine.
- **IME-Aware Bottom Bar (`.imePadding()`)**: Configure `adjustResize` + `.imePadding()` so the **slim accessory bar + primary 3D chunky button** ride up cleanly above the keyboard instead of getting hidden.
- **Custom Slim Accessory Bar**: One-tap keys above the keyboard for `[]`, `{}`, `->`, `==`, `!=`, `O(n)`, `for`, `if` to avoid fighting the `?123` layer.
- **Auto-Format & Live Concept Highlighting**: Auto-format as you type and subtly highlight recognized algorithmic tokens (`hashmap`, `visited`, `left`, `right`, `dp[i]`, etc.) for instant micro-feedback without spoiling the answer.
- **The "Aha!" Diff**: On passing Level 2, show the user's own pseudo-code alongside/stacked with the clean Python solution so they see their thought process turn into production code.

---

## 2. Shared Interactive Visualizer Primitives (Reel / Ascend / Reflect)
Build 4–5 reusable Compose building blocks that AI + scripts can compose via JSON state transitions across **Reel**, **Ascend**, and **Reflect**:
1. **Array / Pointer Strip**: Draggable or animated `L` / `R` / `mid` pointers over cells (Sliding Window, Two Pointers, Binary Search).
2. **Tree / Graph Node Canvas**: Tap-to-traverse or animated BFS/DFS ripples.
3. **Stack / Queue / Heap Tray**: Real-time push/pop/heapify animations.
4. **DP Grid**: 1D/2D table where cells light up as dependencies are read.
5. **5-Second Interactive Micro-Reels**: "Spot the bug" (tap the broken line) or "Time Complexity" quick swipes mixed into the feed.

---

## 3. Vault & Cross-Device Utility ("Bridge to Desktop")
- **5-Minute Warmup**: One-tap button in the Vault to auto-queue your 3 `Cold`est problems as a mini-reel.
- **Send to Laptop (Chrome Extension + Website)**: Queue problems on mobile along with your **Level 1 approach + Level 2 pseudo-code**; open LeetCode on desktop via the Chrome extension/website and your own pseudo-code blueprint is waiting in a collapsible side-note (no spoilers).
- **Android Home Screen Widget**: Minimal 1-card widget showing your `#1 Coldest Vault problem` or `Streak + 5-Min Warmup` for a 1-tap cold start.

---

## 4. Reflect Tab (Scalable Without Panic)
- **No 6-Axis Radar Chart**: Doesn't scale past 10+ topics and induces overwhelm.
- **Leak Meter / Heat-Strip**: Clean vertical stack of horizontal pill-bars sorted by most urgent leak first (showing top 3–4 active leaks, with a collapsed "All Topics" drawer).
- **"Plug the Leak" Animation**: Clearing a Reflect card physically compresses/shrinks the red bar into a green checkmark with a heavy haptic thud.

---

## 5. Tactile Polish & Modes
- **SFX + Haptics**: Pair `button-3d` shadow presses with `HapticFeedback` and subtle rising-pitch audio cues on streaks (with a quick mute toggle).
- **Audio-Only Commute Mode**: Toggle on Reel Mode that reads the problem + 4 approaches aloud and lets you pick A/B/C/D via volume buttons or earbuds.

---

## Later (Not Core Right Now)
- **Company / Interview-Day Filter**: Bias Vault + Reel feed toward specific company tags and countdowns.
