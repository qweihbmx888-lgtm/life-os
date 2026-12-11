---
name: security-review
description: Use when changing auth, OAuth, API keys, storage, uploads, user data, permissions, payments, or release security.
---
# Security Review
- Never store secrets, tokens, passwords, or privileged credentials in source control, client bundles, logs, or screenshots.
- Keep privileged requests server-side and validate inputs and authorization at the server boundary.
- Request least-privilege platform permissions and explain their purpose.
- Validate uploaded files by type and size; protect private media and metadata.
- Review dependency provenance, maintenance, known vulnerabilities, and license before adding packages.
- Minimize personal data collection and provide appropriate retention/deletion behavior.
- Threat-model account linking, payments, exports, and content sent to external AI providers.
- Report severity, user impact, evidence/reproduction, and concrete remediation. Do not claim a complete audit after superficial scanning.
