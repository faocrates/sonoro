# Sonoro — agent entry point

Baseline: supplied Sonoro 1.0.0 source snapshot, 26 November 2026. Read `_bmad-output/project-context.md` before editing. Use `docs/index.md` to load only the context relevant to the task. This is an existing product: preserve its behaviour unless a change is explicitly agreed. Do not treat proposed improvements as implemented requirements. Keep code, tests, README and affected documentation synchronized. Never claim tests passed without execution or identified historical evidence.

## Maintaining Project Knowledge and Session Continuity

The project repository serves as the persistent source of project knowledge across human and AI agent sessions. Do not rely on previous conversations being available to future agents.

- Whenever a task introduces or changes functional requirements, architectural decisions, technology choices, development conventions or implementation status, update the relevant project documentation before considering the task complete.
- Record significant decisions together with their rationale, constraints and trade-offs.
- Keep documentation consistent with the current implementation.
- Clearly distinguish agreed decisions from proposals, assumptions and unresolved questions.
- Record outstanding work, known limitations and significant technical debt in the appropriate documentation.
- Preserve existing project knowledge when restructuring or consolidating documentation.
- Avoid unnecessary duplication of information across documentation files.
- Do not record transient debugging details unless they provide lasting value.
- Do not silently change previously agreed requirements or architectural decisions. Obtain approval first.

At the end of each substantive development task, review whether any project documentation requires updating and report which documentation files were updated, if any.

The objective is to enable any new agent or human contributor to understand the project and continue development effectively without access to previous conversations.
