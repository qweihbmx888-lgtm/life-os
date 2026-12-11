---
name: independent-code-review
description: Use after a feature is implemented to find bugs, UX failures, security gaps, regressions, and unmet acceptance criteria.
---
# Independent Code Review
- Read the request and acceptance criteria before assessing the implementation.
- Trace complete user journeys, including loading, empty, failure, retry, cancel, and permission states.
- Look for dead buttons, fake data, false success messages, race conditions, lifecycle bugs, accessibility and RTL defects.
- Verify integrations return real authenticated data, not mock responses.
- Run targeted automated tests and inspect actual output; reproduce suspected defects.
- Rank findings blocker/high/medium/low with impact, evidence, and fix.
- Do not approve work just because it compiles. Separate build correctness, behavior, visual quality, and release readiness.
- Re-review critical fixes and state remaining risks candidly.
