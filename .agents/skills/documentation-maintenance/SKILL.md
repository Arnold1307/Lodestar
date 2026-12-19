---
name: lodestar-documentation-maintenance
description: Use when documenting Lodestar's intake behavior, REST/events, contracts, implementation status, or local setup.
---

# Lodestar documentation maintenance

Read [the engineering guide](../../../docs/engineering-guide.md), the affected Lodestar specs, and relevant files in `contracts/`.

## Workflow

1. Identify whether the claim concerns intended scope or implemented behavior; label the distinction.
2. Verify API/event claims against contract schemas and fixtures, then against backend code and tests.
3. Keep README, Introduction, local-demo guide, specs, and contracts consistent when their subject changes.
4. Document only local test credentials in local-only context; never include secrets.
5. Check links and `git diff --check`; run the smallest applicable test/build from README.

