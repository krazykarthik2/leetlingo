# LeetLingo — Future To Implement

Core philosophy: **Serious tone, earned dopamine (effort -> struggle -> breakthrough), zero clutter (1 primary chunky button per screen).**

---

## 1. Level 2 — Code-Editor Finesse (Keep the Hardship, Kill Thumb Pain)
- [x] **Hand-Typed Pseudo-Code (No Word-Bank Blocks)**: Free-text typing preserved in `L2PseudoViewDuo`.
- [x] **IME-Aware Bottom Bar (`.imePadding()`)**: Configured `adjustResize` + `Modifier.weight(1f)` + `.imePadding()` so the **slim accessory bar + primary 3D chunky button** stay visible above the virtual keyboard.
- [x] **Custom Slim Accessory Bar**: One-tap keys above the keyboard for `[]`, `{}`, `->`, `==`, `!=`, `O(n)`, `for`, `if` with `TextFieldValue` cursor-after-insert placement.
- [x] **Auto-Format & Live Concept Highlighting**: `ConceptHighlightTransformation` highlights recognized algorithmic tokens (`hashmap`, `visited`, `left`, `right`, `dp`, `stack`, `queue`, etc.) in real time.
- [x] **The "Aha!" Diff**: `L2WinPythonViewDuo` displays the user's own pseudo-code stacked above the clean Python 3 solution.
- [x] **Voice-to-Text Microphone**: Big, accessible `Speak` button (`RecognizerIntent.ACTION_RECOGNIZE_SPEECH`) in the L2 accessory bar.

---

## 2. Shared Interactive Visualizer Primitives (Reel / Ascend / Reflect)
- [x] **Array / Pointer Strip** (`ArrayPointerStrip`): Animated `L` / `R` / `mid` pointers over cells.
- [x] **Tree / Graph Node Canvas** (`TreeGraphNodeCanvas`): Tap-to-traverse / animated BFS/DFS nodes.
- [x] **Stack / Queue / Heap Tray** (`StackQueueHeapTray`): Real-time push/pop tray.
- [x] **DP Grid** (`DpGridVisualizer`): 1D table where cells light up as dependencies are read.
- [x] **5-Second Interactive Micro-Reels** (`MicroReelCard`): "Spot the bug" micro-reels interleaved in `ReelFeedScreen`.

---

## 3. Vault & Cross-Device Utility ("Bridge to Desktop")
- [x] **5-Minute Warmup**: One-tap button in `VaultScreen` to auto-queue your coldest problems.
- [x] **Send to Laptop (Mobile Queue State)**: `Send to Laptop` toggles to `Queued for Laptop` on Vault cards (no Android Share sheet).
- [ ] **Send to Laptop (Chrome Extension + Website)**: Separate Chrome extension & website still to be built.
- [x] **Android Home Screen Widget**: `LeetLingoWidgetProvider` showing `LeetLingo • 5-Min Warmup` and `Coldest Vault` for a 1-tap cold start.

---

## 4. Reflect Tab (Scalable Without Panic)
- [x] **No 6-Axis Radar Chart**: Replaced with scalable horizontal bars.
- [x] **Leak Meter / Heat-Strip**: Sorted by most urgent leak first, showing top 3 active leaks with a collapsed `All Topics` drawer.
- [x] **"Plug the Leak" Animation**: Patched topics turn `AscendGreen` with a `CheckCircle` icon.

---

## 5. Tactile Polish & Modes
- [x] **SFX + Haptics**: `Duo3DButton` presses paired with `HapticFeedbackType.LongPress` and `ToneGenerator` audio cues.
- [x] **Audio-Only Commute Mode**: `TextToSpeech` toggle in `ReelFeedScreen` top bar that reads the problem + 4 approaches aloud.

---

## Also Implemented (Beyond Original List)
- **Authentic Helvetica Typography & Capital Case**: Bundled Windows Helvetica `.ttf` fonts in `res/font/` with tight negative letter spacing and zero all-caps shouting.
- **Zero Emojis**: Replaced all emojis with crisp Material vector icons.
- **Pure Black (`#000000`) Status Bar**: `SystemBarStyle.dark(Color.BLACK)` in `MainActivity`.
- **Onboarding, Auth & Attribute Survey**: Welcome screen, **Continue with Google** (Credential Manager + Firebase Auth), Email/Password Sign Up & Log In, `POST_NOTIFICATIONS` runtime permission request, LeetCode Profile URL capture, and 3-step Attribute Survey (Coding Level, Daily Goal, Primary Target), persisted in `SharedPreferences`.
- **Real Persisted Streak & `In Danger` State**: Streak starts at `0`, grows only on completed learning actions (Reel L2 Win, Attack Gap, or Ascend), resets if a day is missed, and shows `In Danger` in `ReflectRed` until completed.
- **Timely Streak-Ending Notifications**: Daily 9:00 PM `StreakReminderReceiver` via `AlarmManager`.
- **GitHub-Style Activity Calendar**: Powered by `com.kizitonwose.calendar:compose:2.6.0` (`HeatMapCalendar`) reading real per-day activity counts.
- **System Preferences (`SettingsScreen`)**: Appearance (`System` / `Dark` / `Light`), `Daily Streak Reminder`, `Tactile Haptics`, and `Ad-Free Plan` (`₹100 / mo`).
- **Reel UX & Monetization**: Timed progressive reveal, smart first-reel scroll nudge, animated waving-hand `"I know"` CTA, swipe-right `"I Don't Know Yet"` red overlay with auto-scroll, solved-reel filtering, Reel `Share` button with `problem.id`, interstitial ads, and `₹100 / mo` ad-free paywall modal.
- **Dynamic Ascend Algorithm Visualizers**: Per-topic `AscendSlide` engine with interactive `Step Forward` / `Reset` visualizers for Monotonic Stack, Sliding Window, Trie, and Topological Sort.
- **Single-Purpose 5-Step Attack Gap Flow**: Dedicated screens for Core Mental Model, Signature Invariant, Common Interview Trap, Pattern Check, and Patch Code.
- **Minimal Geometric Adaptive Launcher Icon** & **12-Problem Demo Content** in `reels.json`.
- **Ascend `superHARD` Mode**: Replaced `Random Encounter` with a `superHARD` toggle that filters the Reel feed to harder problems.
- **Clean Headers**: Removed `Diagnostic` label in `ReflectScreen`; replaced `Conquered` text tag in `VaultScreen` with **Conquer** (`EmojiEvents`) + **Done** (`CheckCircle`) icon counters.
- **Question ID & Silent LeetCode Sync Rule**: Each Reel displays its Question ID (`problem.id`) and silently syncs completed submissions from the user's LeetCode account (`leetcode_url`) via GraphQL—never asking the user which questions they already did.
- **Social Friends Strip & `InviteFriendsScreen`**: Horizontal friends list sorted by most solved (with weekly solved counts), long-press **Nudge** / **Great** notification actions, and a dedicated **Invite Friends** page showing contacts, `@username`, weekly solved stats, and **Friend Request** vs **Invite** actions.
- **Reel Polish**: 3-node `Share` icon (no Like button), per-reel visible-only timed reveal, double-tap Reel tab & pull-to-refresh, and conditional mascot hiding when the keyboard is open.
- **Android Back Navigation (`BackHandler`)**: Pressing Back across Reel, Reflect, Ascend, Account, and main tabs returns to the previous step/screen instead of exiting the app.
- **Editable Account Profile**: Removed mascot from `AccountScreen` and added persistent `Edit Profile` (Name, Email/Handle, LeetCode URL).

---

## 6. Color Philosophy & Accessibility (Emotion + Contrast)
Each tab/mode uses a deliberate emotional color with WCAG-safe contrast:

| Mode | Emotion | Primary Hex | Dark / 3D Shadow | Soft Surface | Text on Primary |
|---|---|---|---|---|---|
| **Reel** | Curiosity & Flow | `#1CB0F6` (Electric Blue) | `#1482B8` | `#EAF7FE` | `#FFFFFF` |
| **Reflect** | Urgency & Tension | `#FF4B4B` (Crimson Red) | `#CC3131` | `#FFEEEE` | `#FFFFFF` |
| **Ascend** | Mastery & Calm | `#58CC02` (Emerald Green) | `#46A302` | `#EFFCE6` | `#FFFFFF` |
| **Vault** | Ownership & Trophy | `#FFC800` (Amber Gold) | `#D9A600` | `#FFF9E0` | `#2B2100` (Dark Brown for WCAG AA+) |
| **Account / Grit** | Focus & Grounding | `#5C4033` (Warm Espresso Brown) / `#121214` (Pitch) | `#3D2920` | `#F5EFEA` | `#FFFFFF` |

---

## 7. Psychological UX & Addiction Loop
- **1-Thumb Gravity Rule**: All primary interactions live in the bottom 60% of the screen.
- **Variable Reward Pacing**: Never serve 3 heavy cards in a row. Alternate `5s Reflex` -> `15s Pattern` -> `15s Visual X-Ray`.
- **Zero-Dead-End Transitions**: Finishing a Reflect card offers a 1-tap *"Test in a Reel"* bridge; failing a Reel twice offers *"See Visual X-Ray"*.

---

## Related Specs
- [CONTENT_FORMATS.md](./CONTENT_FORMATS.md) — 15 fast, thumb-friendly Reel question formats.
- [BUILDING_BLOCK_CONTENT_SYSTEM.md](./BUILDING_BLOCK_CONTENT_SYSTEM.md) — Generalizable, AI-autonomous Scene Engine & JSON DSL for any visualization.
- [SFXHaptics.md](./SFXHaptics.md) — Tactile SFX & Haptics event matrix, rising-pitch streak design, and `genmp3/` prototypes.
