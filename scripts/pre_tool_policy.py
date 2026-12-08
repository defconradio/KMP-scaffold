#!/usr/bin/env python3
"""GH-600 Domain 6 preToolUse guardrail for KMP-scaffold.

Reads a hook payload (`toolName`, `toolArgs`, `cwd`, `sessionId`) on stdin, evaluates it
with the same policy the Kotlin `EvaluatePreToolUseUseCase` encodes, and prints the
permission-decision JSON the hook runner expects:

  {"permissionDecision":"deny","permissionDecisionReason":"..."}

The Kotlin use case is the source of truth and is unit-tested; this script is the hook
entry point that CI self-tests (".github/workflows/orchestration.yml"). Keeping the policy
in Kotlin and the IO here mirrors the Domain 4/5 split (pure slice + thin seam).

Cloud-agent notes: Linux only, cwd is /workspace when the repo is cloned, non-interactive —
this script never prompts and always exits 0 so a broken hook fails open.
"""

from __future__ import annotations

import json
import re
import sys

SHELL_TOOLS = {"bash", "powershell"}
PROTECTED_REFS = {"master", "main"}
SHELL_OPERATORS = {"&&", "||", ";", "|", ">", "<"}
PUSH_RE = re.compile(r"\bgit\s+push\b")


def extract_push(command: str) -> dict | None:
    """Return push targets/refspecs, or None when the command has no `git push`."""
    tokens = [tok for tok in re.split(r"\s+", command) if tok]
    try:
        git_index = tokens.index("git")
    except ValueError:
        return None
    if tokens[git_index + 1 : git_index + 2] != ["push"]:
        return None

    start = git_index + 2
    stop = next((i for i in range(start, len(tokens)) if tokens[i] in SHELL_OPERATORS), len(tokens))
    args = [tok.strip("'\"") for tok in tokens[start:stop]]

    forced = any(a == "--force" or a == "--force-with-lease" or (a.startswith("-") and not a.startswith("--") and "f" in a) for a in args)
    positional = [a for a in args if not a.startswith("-")]
    refspecs = positional[1:]  # positional[0] is the remote
    targets = []
    for spec in refspecs:
        ref = spec.split(":")[-1]
        targets.append(ref.removeprefix("refs/heads/"))
    return {"targets": targets, "refspecs": refspecs, "forced": forced}


def evaluate(payload: dict) -> dict:
    """Deterministic push policy; allows everything it cannot classify (fails open)."""
    tool_name = str(payload.get("toolName", ""))
    if tool_name.lower() not in SHELL_TOOLS:
        return allow("No shell push policy applies to this tool call.")

    args = payload.get("toolArgs")
    if isinstance(args, str):
        try:
            args = json.loads(args)
        except json.JSONDecodeError:
            args = {}
    command = args.get("command", "") if isinstance(args, dict) else ""

    if not command or not PUSH_RE.search(command):
        return allow("No git push in command.")

    push = extract_push(command)
    if push is None:
        return allow("No git push in command.")

    protected = next((t for t in push["targets"] if t in PROTECTED_REFS), None)
    if protected:
        return deny(
            f"Direct push to protected branch '{protected}' is blocked by policy. "
            "Push a feature branch and open a pull request instead."
        )
    if not push["refspecs"]:
        return deny(
            "git push without a refspec cannot prove the target is not a protected branch. "
            "Push explicitly: git push -u origin <branch>."
        )
    return allow(
        f"Feature-branch push to '{', '.join(push['targets'])}' allowed; "
        "the branch ruleset still gates master."
    )


def allow(reason: str) -> dict:
    return {"permissionDecision": "allow", "permissionDecisionReason": reason}


def deny(reason: str) -> dict:
    return {"permissionDecision": "deny", "permissionDecisionReason": reason}


def main() -> int:
    raw = sys.stdin.read()
    try:
        payload = json.loads(raw) if raw.strip() else {}
    except json.JSONDecodeError as exc:
        print(f"guardrail hook received non-JSON payload: {exc}", file=sys.stderr)
        return 0  # fail open
    if not isinstance(payload, dict):
        payload = {}
    print(json.dumps(evaluate(payload)))
    return 0


if __name__ == "__main__":
    sys.exit(main())
