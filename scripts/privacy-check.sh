#!/usr/bin/env bash
set -euo pipefail

# AOTurbo Privacy, Secret, and Commit Hygiene Checker
# Portable across macOS (BSD) and Linux (GNU) environments.
#
# Usage:
#   ./scripts/privacy-check.sh --staged
#   ./scripts/privacy-check.sh --repo
#   ./scripts/privacy-check.sh --commit-msg <path-to-commit-msg-file>

RED='\033[0;31m'
YELLOW='\033[0;33m'
GREEN='\033[0;32m'
NC='\033[0m'

fail() {
  printf "${RED}[privacy-check] ERROR:${NC} %s\n" "$1" >&2
}

info() {
  printf "${GREEN}[privacy-check]${NC} %s\n" "$1"
}

warn() {
  printf "${YELLOW}[privacy-check] WARN:${NC} %s\n" "$1" >&2
}

# Build regexes dynamically so this script does not match itself when audited.
PATH_RE='(/(Users|home)/[A-Za-z0-9._-]+|C:\\Users\\[A-Za-z0-9._-]+)'
KEY_HEADER_RE='-----BEGIN ([A-Z ]+)?(PRIVATE KEY|CERTIFICATE)-----'
TOKEN_RE='(ghp_[A-Za-z0-9]{20,}|github_pat_[A-Za-z0-9_]{20,}|AKIA[0-9A-Z]{16})'
DEVICE_RE='(SM-[A-Z][0-9]{3}[A-Za-z0-9]*|adb[[:space:]]+-s[[:space:]]+[A-Za-z0-9.:-]{6,}|ro\.serialno[[:space:]]*[:=][[:space:]]*[A-Za-z0-9]+|IMEI[[:space:]]*[:=][[:space:]]*[0-9]{14,15})'

FORBIDDEN_FILE_RE='(^|/)(local\.properties|keystore\.properties|signing\.properties|google-services\.json|\.env(\..*)?|adbkey(\.pub)?|dump[^/]*\.txt|dexopt[^/]*\.txt|logcat[^/]*\.txt|device[^/]*\.txt|bugreport[^/]*\.zip)$|\.(jks|keystore|p12|pfx|pem|pk8|der|key|apk|aab|apks|log)$'

is_self_or_binary() {
  local path="$1"
  case "$path" in
    scripts/privacy-check.sh|gradle/wrapper/gradle-wrapper.jar|*.png|*.jpg|*.jpeg|*.webp|*.ico|*.jar)
      return 0
      ;;
  esac
  return 1
}

check_filenames() {
  local files="$1"
  local violations=""
  while IFS= read -r f; do
    [ -z "$f" ] && continue
    if printf '%s\n' "$f" | grep -Eq "$FORBIDDEN_FILE_RE"; then
      violations="${violations}  - ${f}\n"
    fi
  done <<< "$files"

  if [ -n "$violations" ]; then
    fail "Forbidden sensitive, build, or device-specific file(s) detected:"
    printf "%b" "$violations" >&2
    return 1
  fi
  return 0
}

scan_text_content() {
  local label="$1"
  local content="$2"
  local found=0

  if printf '%s\n' "$content" | grep -En "$PATH_RE" >/dev/null 2>&1; then
    fail "Local filesystem/username path detected in ${label}:"
    printf '%s\n' "$content" | grep -En "$PATH_RE" >&2
    found=1
  fi

  if printf '%s\n' "$content" | grep -En "$KEY_HEADER_RE" >/dev/null 2>&1; then
    fail "Private key or certificate block detected in ${label}:"
    printf '%s\n' "$content" | grep -En "$KEY_HEADER_RE" >&2
    found=1
  fi

  if printf '%s\n' "$content" | grep -En "$TOKEN_RE" >/dev/null 2>&1; then
    fail "Potential API token or credential detected in ${label}:"
    printf '%s\n' "$content" | grep -En "$TOKEN_RE" >&2
    found=1
  fi

  if printf '%s\n' "$content" | grep -En "$DEVICE_RE" >/dev/null 2>&1; then
    fail "Potential personal device model/serial/IMEI detected in ${label}:"
    printf '%s\n' "$content" | grep -En "$DEVICE_RE" >&2
    found=1
  fi

  return "$found"
}

check_staged() {
  local staged_files
  staged_files="$(git diff --cached --name-only --diff-filter=ACMR)"

  if [ -z "$staged_files" ]; then
    info "No staged files to check."
    return 0
  fi

  local failed=0
  check_filenames "$staged_files" || failed=1

  while IFS= read -r f; do
    [ -z "$f" ] && continue
    if is_self_or_binary "$f"; then
      continue
    fi
    local added_lines
    added_lines="$(git diff --cached --unified=0 -- "$f" | grep -E '^\+[^+]' | sed 's/^+//' || true)"
    if [ -n "$added_lines" ]; then
      scan_text_content "staged changes (${f})" "$added_lines" || failed=1
    fi
  done <<< "$staged_files"

  if [ "$failed" -ne 0 ]; then
    fail "Pre-commit privacy check FAILED. Remove sensitive/system/device info before committing."
    return 1
  fi

  info "Staged changes passed privacy & security hygiene checks."
  return 0
}

check_repo() {
  local tracked_files
  tracked_files="$(git ls-files)"

  local failed=0
  check_filenames "$tracked_files" || failed=1

  while IFS= read -r f; do
    [ -z "$f" ] && continue
    [ ! -f "$f" ] && continue
    if is_self_or_binary "$f"; then
      continue
    fi
    local content
    content="$(cat "$f")"
    if [ -n "$content" ]; then
      scan_text_content "$f" "$content" || failed=1
    fi
  done <<< "$tracked_files"

  if [ "$failed" -ne 0 ]; then
    fail "Repository privacy audit FAILED."
    return 1
  fi

  info "Repository passed privacy & security hygiene checks."
  return 0
}

check_commit_msg() {
  local msg_file="$1"
  if [ ! -f "$msg_file" ]; then
    fail "Commit message file not found: $msg_file"
    return 1
  fi

  # Strip git comments
  local clean_msg
  clean_msg="$(grep -v '^#' "$msg_file" || true)"
  local subject
  subject="$(printf '%s\n' "$clean_msg" | awk 'NF {print; exit}')"

  if [ -z "$subject" ]; then
    fail "Commit message cannot be empty."
    return 1
  fi

  local failed=0

  # Allow standard Merge / Revert messages; otherwise enforce Conventional Commits
  if ! printf '%s\n' "$subject" | grep -Eq '^(Merge |Revert "|(feat|fix|docs|style|refactor|perf|test|build|ci|chore|revert)(\([a-z0-9/_-]+\))?!?: .{3,})'; then
    fail "Commit subject does not follow Conventional Commits:"
    printf "  Got:      %s\n" "$subject" >&2
    printf "  Expected: <type>(<optional-scope>): <description>\n" >&2
    printf "  Types:    feat, fix, docs, style, refactor, perf, test, build, ci, chore, revert\n" >&2
    failed=1
  fi

  if [ "${#subject}" -gt 100 ]; then
    fail "Commit subject exceeds 100 characters (${#subject} chars): $subject"
    failed=1
  fi

  # Scan commit message for leaked local paths, tokens, device IDs, or private LAN IPs
  scan_text_content "commit message" "$clean_msg" || failed=1

  local ip_re='(192\.168\.[0-9]{1,3}\.[0-9]{1,3}|10\.[0-9]{1,3}\.[0-9]{1,3}\.[0-9]{1,3}|172\.(1[6-9]|2[0-9]|3[0-1])\.[0-9]{1,3}\.[0-9]{1,3})'
  if printf '%s\n' "$clean_msg" | grep -Eq "$ip_re"; then
    fail "Private LAN IP address detected in commit message."
    failed=1
  fi

  if [ "$failed" -ne 0 ]; then
    return 1
  fi

  info "Commit message passed format and privacy checks."
  return 0
}

case "${1:-}" in
  --staged)
    check_staged
    ;;
  --repo)
    check_repo
    ;;
  --commit-msg)
    if [ -z "${2:-}" ]; then
      fail "Missing commit message file path."
      exit 2
    fi
    check_commit_msg "$2"
    ;;
  *)
    printf "Usage: %s [--staged | --repo | --commit-msg <file>]\n" "$0" >&2
    exit 2
    ;;
esac
