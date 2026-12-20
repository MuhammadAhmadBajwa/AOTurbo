#!/usr/bin/env bash
set -euo pipefail

# Configure local Git repository to use the versioned .githooks directory.
REPO_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$REPO_ROOT"

chmod +x .githooks/pre-commit .githooks/commit-msg scripts/privacy-check.sh scripts/setup-hooks.sh
git config core.hooksPath .githooks

printf "[setup-hooks] Configured git core.hooksPath -> .githooks\n"
printf "[setup-hooks] Active hooks: pre-commit (privacy guard), commit-msg (Conventional Commits + privacy)\n"
