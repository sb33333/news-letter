---
name: docs-edit-delegation
description: Delegate documentation changes to a subagent and verify the result against docs/AGENTS.md. Use for requested edits to repository documentation.
---

# Documentation edit delegation

Use this skill when the user asks to change documentation in this repository. The goal is a reviewed documentation change that follows the repository's documentation rules.

## Workflow

1. Read `docs/AGENTS.md` and any more specific `AGENTS.md` that applies to the target files. Treat those instructions as authoritative for the task.
2. Identify the requested files and change scope. Check nearby and referenced documentation for statements that could conflict with the proposed change. Compare their content and latest update dates when a conflict is possible.
3. If documents conflict, create an HTML report under `docs/reports` that makes the conflicting passages easy to compare and shows each document's latest update date. Ask the user which content to treat as correct, and pause the dependent documentation edits until they decide.
4. Delegate the scoped edit to a subagent. Give it the relevant repository instructions, target files, user intent, and any conflict findings. Ask it to return changed paths and a concise summary of edits; it must not broaden scope or resolve policy/content conflicts by guessing.
5. Review the actual diff yourself. Verify every changed file against `docs/AGENTS.md` and applicable local instructions, check that the requested meaning is preserved, and look for unintended edits or new contradictions. Fix issues or send a focused follow-up to the subagent, then review the resulting diff again.
6. Follow `docs/AGENTS.md`'s Git workflow: create/use the `docs` branch for documentation changes and raise a pull request. Do not claim the PR exists unless it was actually created. If repository state, permissions, or missing information prevents a required step, report the blocker clearly.
7. Report the files changed, the checks performed against the repository rules, any conflict report or unresolved blocker, and the branch/PR outcome.

## Delegation boundaries

- Use a subagent only as part of this skill's requested documentation-edit workflow. The parent agent remains responsible for checking instructions, reviewing the diff, and reporting the outcome.
- Provide the subagent the minimum relevant context and ask it to preserve unrelated work in the shared checkout.
- Do not let the subagent decide between conflicting documentation sources without user direction.
- Do not send external messages beyond the repository's requested pull request workflow.
