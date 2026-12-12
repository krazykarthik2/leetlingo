"""
Agentic Content Generator for LeetLingo
Allows batch-ingesting algorithms, brain twisters, and interactive building-block visualizations on-the-fly.
Decoupled completely from application code.
"""

import json
import os
import sys

REELS_PATH = os.path.join("app", "src", "main", "assets", "content", "reels", "reels.json")
CONCEPTS_PATH = os.path.join("app", "src", "main", "assets", "content", "concepts", "concepts.json")
VALID_BLOCK_TYPES = {"ARRAY_POINTERS", "STACK_QUEUE", "DP_GRID", "TREE_GRAPH"}


def validate_visual_spec(spec, kind, reel_id):
    if spec is None:
        return
    assert isinstance(spec, dict), f"Reel {reel_id} {kind} must be dict or null"
    assert spec.get("blockType") in VALID_BLOCK_TYPES, (
        f"Reel {reel_id} {kind}.blockType must be in {VALID_BLOCK_TYPES}"
    )
    steps = spec.get("steps", [])
    is_problem = kind == "problemVisual"
    min_steps = 1 if is_problem else 2
    max_steps = 2 if is_problem else 4
    max_caption = 68 if is_problem else 88
    assert min_steps <= len(steps) <= max_steps, (
        f"Reel {reel_id} {kind}.steps must have {min_steps}..{max_steps} steps"
    )
    block = spec["blockType"]
    for idx, step in enumerate(steps):
        cap = step.get("caption", "")
        assert isinstance(cap, str) and cap.strip(), f"Reel {reel_id} {kind}.steps[{idx}] missing caption"
        assert len(cap) <= max_caption, (
            f"Reel {reel_id} {kind}.steps[{idx}].caption too long ({len(cap)} > {max_caption})"
        )
        arr = step.get("array") or []
        nodes = step.get("nodes") or []
        stk = step.get("stackItems") or []
        dp = step.get("dpValues") or []
        assert len(arr) <= 6, f"Reel {reel_id} {kind}.steps[{idx}].array > 6 items"
        assert len(nodes) <= 5, f"Reel {reel_id} {kind}.steps[{idx}].nodes > 5 items"
        assert len(stk) <= 5, f"Reel {reel_id} {kind}.steps[{idx}].stackItems > 5 items"
        assert len(dp) <= 6, f"Reel {reel_id} {kind}.steps[{idx}].dpValues > 6 items"
        if block == "ARRAY_POINTERS":
            assert len(arr) >= 2, f"Reel {reel_id} {kind}.steps[{idx}] needs array >= 2"
            l = step.get("leftIdx", 0)
            r = step.get("rightIdx", len(arr) - 1)
            assert 0 <= l < len(arr) and 0 <= r < len(arr), (
                f"Reel {reel_id} {kind}.steps[{idx}] pointer out of bounds"
            )
            m = step.get("midIdx")
            if m is not None:
                assert 0 <= m < len(arr), f"Reel {reel_id} {kind}.steps[{idx}] midIdx out of bounds"
        elif block == "TREE_GRAPH":
            assert len(nodes) >= 2, f"Reel {reel_id} {kind}.steps[{idx}] needs nodes >= 2"
            for a in step.get("activeIndices", []):
                assert 0 <= a < len(nodes), f"Reel {reel_id} {kind}.steps[{idx}] activeIndices out of bounds"
        elif block == "DP_GRID":
            assert len(dp) >= 2, f"Reel {reel_id} {kind}.steps[{idx}] needs dpValues >= 2"
            ai = step.get("activeIndex", 0)
            assert 0 <= ai < len(dp), f"Reel {reel_id} {kind}.steps[{idx}] activeIndex out of bounds"


def add_reel(problem_dict):
    os.makedirs(os.path.dirname(REELS_PATH), exist_ok=True)
    reels = []
    if os.path.exists(REELS_PATH):
        with open(REELS_PATH, "r", encoding="utf-8") as f:
            try:
                reels = json.load(f)
            except Exception:
                reels = []

    if any(r.get("id") == problem_dict.get("id") for r in reels):
        print(f"[SKIP] Problem with ID {problem_dict.get('id')} already exists.")
        return

    validate_visual_spec(problem_dict.get("problemVisual"), "problemVisual", problem_dict.get("id"))
    validate_visual_spec(problem_dict.get("solutionVisual"), "solutionVisual", problem_dict.get("id"))

    reels.append(problem_dict)
    with open(REELS_PATH, "w", encoding="utf-8") as f:
        json.dump(reels, f, indent=2)
    print(f"[SUCCESS] Appended '{problem_dict.get('title')}' into {REELS_PATH}")


def validate_content():
    print("--- VALIDATING LEETLINGO CONTENT INTEGRITY ---")
    if not os.path.exists(REELS_PATH):
        print(f"[ERROR] Missing {REELS_PATH}")
        return False

    with open(REELS_PATH, "r", encoding="utf-8") as f:
        reels = json.load(f)
        print(f"Found {len(reels)} reel problems.")
        for r in reels:
            assert "id" in r and "title" in r and "statement" in r
            assert len(r["statement"]) <= 135, f"Reel {r['id']} statement exceeds 135 chars ({len(r['statement'])})"
            assert len(r.get("options", [])) == 4, f"Reel {r['id']} must have exactly 4 options!"
            correct_opts = [o for o in r["options"] if o.get("isCorrect")]
            assert len(correct_opts) == 1, f"Reel {r['id']} must have exactly 1 correct option!"
            assert "pythonSolution" in r
            validate_visual_spec(r.get("problemVisual"), "problemVisual", r["id"])
            validate_visual_spec(r.get("solutionVisual"), "solutionVisual", r["id"])
            pv = r["problemVisual"]["blockType"] if r.get("problemVisual") else "none"
            sv = r["solutionVisual"]["blockType"] if r.get("solutionVisual") else "none"
            print(f"  - [{r['category'].upper()}] {r['title']} ({r['topic']}) [pVis={pv}, sVis={sv}] -> OK")

    if os.path.exists(CONCEPTS_PATH):
        with open(CONCEPTS_PATH, "r", encoding="utf-8") as f:
            concepts = json.load(f)
            print(f"Found {len(concepts)} frontier concepts.")
            for c in concepts:
                print(f"  - Concept: {c['name']} -> OK")

    print("--- ALL CONTENT VALIDATED SUCCESSFULLY ---")
    return True


if __name__ == "__main__":
    if len(sys.argv) > 1 and sys.argv[1] == "--validate":
        validate_content()
    else:
        with open(REELS_PATH, "r", encoding="utf-8") as f:
            existing = json.load(f)
        sample_twister = {
            "id": f"reel_{len(existing) + 1:03d}",
            "title": "Missing Number in Range",
            "category": "brain_twister",
            "difficulty": "Easy",
            "topic": "Bit Manipulation & Math",
            "statement": "Given an array nums containing n distinct numbers in [0, n], return the only missing number.",
            "inputSample": "nums = [3, 0, 1]",
            "outputSample": "2",
            "patternTag": "Gauss Sum or XOR",
            "options": [
                {
                    "id": "opt_1",
                    "title": "Gauss Formula n*(n+1)//2",
                    "description": "Subtract sum(nums) from expected sum",
                    "isCorrect": True,
                    "explanation": "Runs in O(n) time and O(1) space!"
                },
                {
                    "id": "opt_2",
                    "title": "Sorting",
                    "description": "Sort and check index mismatches",
                    "isCorrect": False,
                    "explanation": "Sorting requires O(n log n) time."
                },
                {
                    "id": "opt_3",
                    "title": "Nested Search",
                    "description": "Check each i from 0..n in nums",
                    "isCorrect": False,
                    "explanation": "Takes O(n^2) time."
                },
                {
                    "id": "opt_4",
                    "title": "Frequency Array",
                    "description": "Allocate array of size n+1",
                    "isCorrect": False,
                    "explanation": "Uses O(n) extra memory."
                }
            ],
            "pseudoKeywords": ["sum", "expected", "len", "n", "minus"],
            "pseudoHint": "Calculate expected sum n*(n+1)//2, then subtract sum(nums).",
            "pythonSolution": "def missingNumber(nums: list[int]) -> int:\n    n = len(nums)\n    expected = n * (n + 1) // 2\n    return expected - sum(nums)",
            "leetCodeSlug": "missing-number",
            "problemVisual": {
                "title": "Range [0..3] vs Array",
                "blockType": "ARRAY_POINTERS",
                "interactivePrompt": "Tap cells to see which value from 0..3 is missing",
                "steps": [
                    {
                        "caption": "Array has 3 elements for n=3; 2 is absent from [0,1,2,3].",
                        "badge": "n = 3",
                        "array": [3, 0, 1],
                        "leftIdx": 0,
                        "rightIdx": 2
                    }
                ]
            },
            "solutionVisual": None
        }
        add_reel(sample_twister)
        validate_content()
