#!/usr/bin/env bash
set -euo pipefail

# AOTurbo Privacy, Secret, and Commit Hygiene Checker
# Portable across macOS (BSD bash 3.2+/grep) and Linux (GNU bash/grep).
#
# Usage:
#   ./scripts/privacy-check.sh --staged
#   ./scripts/privacy-check.sh --repo
#   ./scripts/privacy-check.sh --commit-msg <path-to-commit-msg-file>
#   ./scripts/privacy-check.sh --commit-range <git-rev-range>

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

# Build sensitive regexes dynamically so this script can be audited without self-matching.
PATH_RE='(/'"(Users|home)"'/[A-Za-z0-9._-]+|C:\\'"Users"'\\[A-Za-z0-9._-]+)'
KEY_HEADER_RE='-----''BEGIN ([A-Z ]+)?(PRIVATE KEY|PRIVATE KEY BLOCK|CERTIFICATE)-----'
TOKEN_RE='((''ghp|gho|ghu|ghs|ghr'')_[A-Za-z0-9]{20,}|''github_pat''_[A-Za-z0-9_]{20,}|''AKIA''[0-9A-Z]{16}|''AIza''[0-9A-Za-z_-]{35})'
DEVICE_CASE_RE='(''SM''-[A-Z][0-9]{3}[A-Za-z0-9]*|adb[[:space:]]+-s[[:space:]]+[A-Za-z0-9.:-]{6,})'
DEVICE_ICASE_RE='(ro\.(boot\.)?serialno[[:space:]]*[:=][[:space:]]*[A-Za-z0-9]+|''imei''[[:space:]]*[:=][[:space:]]*[0-9]{14,15})'

# Case-insensitive forbidden filename / path patterns (aligned with .gitignore).
FORBIDDEN_FILE_RE='(^|/)(local\.properties|keystore\.properties|signing\.properties|google-services\.json|\.env(\..*)?|adbkey(\.pub)?|dump[^/]*\.txt|dexopt[^/]*\.txt|logcat[^/]*\.txt|device[^/]*\.txt|bugreport[^/]*\.zip)$|(^|/)secrets/|\.(jks|keystore|p12|pfx|pem|pk8|der|crt|key|apk|aab|apks|log|hprof)$'

is_known_binary_ext() {
  local lower_path
  lower_path="$(printf '%s' "$1" | tr '[:upper:]' '[:lower:]')"
  case "$lower_path" in
    gradle/wrapper/gradle-wrapper.jar|*.png|*.jpg|*.jpeg|*.webp|*.ico|*.jar|*.gif|*.ttf|*.otf|*.woff|*.woff2)
      return 0
      ;;
  esac
  return 1
}

has_content() {
  local filepath="$1"
  [ -s "$filepath" ]
}

match_line_numbers() {
  local flags="$1"
  local pattern="$2"
  local filepath="$3"
  LC_ALL=C grep "$flags" -e "$pattern" -- "$filepath" 2>/dev/null \
    | cut -d: -f1 \
    | tr '\n' ',' \
    | sed 's/,$//'
}

check_filename() {
  local f="$1"
  if printf '%s\n' "$f" | grep -Eiq "$FORBIDDEN_FILE_RE"; then
    return 1
  fi
  return 0
}

scan_file_content() {
  local label="$1"
  local filepath="$2"
  local found=0
  local lines=""

  if ! has_content "$filepath"; then
    return 0
  fi

  lines="$(match_line_numbers "-aEn" "$PATH_RE" "$filepath" || true)"
  if [ -n "$lines" ]; then
    fail "Local filesystem/username path detected in ${label} (line(s): ${lines}; content redacted)."
    found=1
  fi

  lines="$(match_line_numbers "-aEn" "$KEY_HEADER_RE" "$filepath" || true)"
  if [ -n "$lines" ]; then
    fail "Private key or certificate block detected in ${label} (line(s): ${lines}; content redacted)."
    found=1
  fi

  lines="$(match_line_numbers "-aEn" "$TOKEN_RE" "$filepath" || true)"
  if [ -n "$lines" ]; then
    fail "Potential API token or credential detected in ${label} (line(s): ${lines}; content redacted)."
    found=1
  fi

  lines="$(match_line_numbers "-aEn" "$DEVICE_CASE_RE" "$filepath" || true)"
  if [ -n "$lines" ]; then
    fail "Potential personal device model/serial detected in ${label} (line(s): ${lines}; content redacted)."
    found=1
  fi

  lines="$(match_line_numbers "-aEin" "$DEVICE_ICASE_RE" "$filepath" || true)"
  if [ -n "$lines" ]; then
    fail "Potential personal device serial/IMEI detected in ${label} (line(s): ${lines}; content redacted)."
    found=1
  fi

  return "$found"
}

TEMP_DIR="$(mktemp -d)"
cleanup() {
  if [ -n "$TEMP_DIR" ] && [ -d "$TEMP_DIR" ]; then
    rm -rf "$TEMP_DIR"
  fi
}
trap cleanup EXIT

make_temp_file() {
  mktemp "${TEMP_DIR}/tmp.XXXXXX"
}

check_staged() {
  local tmp_blob
  tmp_blob="$(make_temp_file)"

  local any_staged=0
  local failed=0
  local forbidden_files=()

  while IFS= read -r -d '' f; do
    [ -z "$f" ] && continue
    any_staged=1

    if ! check_filename "$f"; then
      forbidden_files+=("$f")
      failed=1
      continue
    fi

    local mode
    mode="$(git ls-files --stage -- "$f" | awk 'NR==1 {print $1}')"
    if [ "$mode" = "120000" ]; then
      fail "Staged symlink is not permitted: ${f}"
      failed=1
      continue
    fi

    if is_known_binary_ext "$f"; then
      continue
    fi

    # Scan the exact staged index blob so leading '+' lines and unstaged edits cannot bypass checks.
    if git show ":$f" > "$tmp_blob" 2>/dev/null; then
      scan_file_content "staged file (${f})" "$tmp_blob" || failed=1
    fi
  done < <(git diff --cached --name-only --diff-filter=ACMR -z)

  if [ "$any_staged" -eq 0 ]; then
    info "No staged files to check."
    return 0
  fi

  if [ "${#forbidden_files[@]}" -gt 0 ]; then
    fail "Forbidden sensitive, build, or device-specific file(s) staged:"
    local item
    for item in "${forbidden_files[@]}"; do
      printf '  - %s\n' "$item" >&2
    done
  fi

  if [ "$failed" -ne 0 ]; then
    fail "Pre-commit privacy check FAILED. Remove sensitive/system/device info before committing."
    return 1
  fi

  info "Staged changes passed privacy & security hygiene checks."
  return 0
}

check_repo() {
  local failed=0
  local forbidden_files=()

  while IFS= read -r -d '' f; do
    [ -z "$f" ] && continue

    if ! check_filename "$f"; then
      forbidden_files+=("$f")
      failed=1
      continue
    fi

    if [ -L "$f" ]; then
      fail "Tracked symlink is not permitted: ${f}"
      failed=1
      continue
    fi

    [ ! -f "$f" ] && continue
    if is_known_binary_ext "$f"; then
      continue
    fi

    scan_file_content "$f" "$f" || failed=1
  done < <(git ls-files -z)

  if [ "${#forbidden_files[@]}" -gt 0 ]; then
    fail "Forbidden sensitive, build, or device-specific file(s) tracked in repository:"
    local item
    for item in "${forbidden_files[@]}"; do
      printf '  - %s\n' "$item" >&2
    done
  fi

  if [ "$failed" -ne 0 ]; then
    fail "Repository privacy audit FAILED."
    return 1
  fi

  info "Repository passed privacy & security hygiene checks."
  return 0
}

check_commit_msg() {
  local msg_file="$1"
  local mode="${2:-hook}"
  if [ ! -f "$msg_file" ]; then
    fail "Commit message file not found: $msg_file"
    return 1
  fi

  local scan_file
  scan_file="$(make_temp_file)"
  local subject_file
  subject_file="$(make_temp_file)"

  if [ "$mode" = "raw" ]; then
    cp "$msg_file" "$scan_file"
    cp "$msg_file" "$subject_file"
  else
    # In git hook mode, discard everything from the scissors line onward, scan the full message
    # before stripping comment lines, and strip ^# only for subject extraction.
    sed '/^# -\{24,\} >8 -\{24,\}$/,$d' "$msg_file" > "$scan_file"
    LC_ALL=C grep -av -e '^#' -- "$scan_file" > "$subject_file" || true
  fi

  local subject
  subject="$(awk 'NF {print; exit}' "$subject_file")"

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
  scan_file_content "commit message" "$scan_file" || failed=1

  # Match RFC 1918 LAN IPs only on non-version boundaries (avoids false positives like 110.1.2.3)
  local ip_re='(^|[^0-9.])(192\.168\.[0-9]{1,3}\.[0-9]{1,3}|10\.[0-9]{1,3}\.[0-9]{1,3}\.[0-9]{1,3}|172\.(1[6-9]|2[0-9]|3[0-1])\.[0-9]{1,3}\.[0-9]{1,3})([^0-9.]|$)'
  local ip_lines
  ip_lines="$(match_line_numbers "-aEn" "$ip_re" "$scan_file" || true)"
  if [ -n "$ip_lines" ]; then
    fail "Private LAN IP address detected in commit message (line(s): ${ip_lines}; content redacted)."
    failed=1
  fi

  if [ "$failed" -ne 0 ]; then
    return 1
  fi

  info "Commit message passed format and privacy checks."
  return 0
}

check_commit_range() {
  local rev_range="$1"
  local tmp_msg
  tmp_msg="$(make_temp_file)"

  local count=0
  local failed=0
  local shas
  shas="$(git rev-list "$rev_range")"

  if [ -z "$shas" ]; then
    info "No commits in range ${rev_range}."
    return 0
  fi

  while IFS= read -r sha; do
    [ -z "$sha" ] && continue
    count=$((count + 1))
    git show -s --format=%B "$sha" > "$tmp_msg"
    if ! check_commit_msg "$tmp_msg" "raw"; then
      fail "Commit ${sha} failed commit-message validation."
      failed=1
    fi
  done <<< "$shas"

  if [ "$failed" -ne 0 ]; then
    return 1
  fi

  info "Validated ${count} commit(s) in range ${rev_range}."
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
  --commit-range)
    if [ -z "${2:-}" ]; then
      fail "Missing git revision range."
      exit 2
    fi
    check_commit_range "$2"
    ;;
  *)
    printf "Usage: %s [--staged | --repo | --commit-msg <file> | --commit-range <rev-range>]\n" "$0" >&2
    exit 2
    ;;
esac
