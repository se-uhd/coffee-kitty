#!/usr/bin/env bash
# Checks commit messages against the format of doc/adr/013-limits-for-text.md with the copies of the scripts of ai-slop
# in .ai-slop/, whose settings are .ai-slop/commit-format.json (doc/adr/031-tools-for-the-checks-of-text.md).
#
#   scripts/check-commit-message.sh <file>             checks the message in <file>, as the commit-msg hook does
#   scripts/check-commit-message.sh --range <a>..<b>   checks each commit in the range, except merges and bots
#
# Exits with 1 and prints each violation when a message breaks the format, and with 2 on a usage or git error.
set -euo pipefail

copies=$(cd "$(dirname "$0")/../.ai-slop" && pwd)
status=0

if [[ ${1:-} == --range && $# -eq 2 ]]; then
    python3 -B "$copies/check_commit_range.py" --config "$copies/commit-format.json" "$2" || status=$?
    subjects=$(git log --no-merges --format='%ae %s' "$2" -- | sed '/^[^ ]*\[bot\]@/d; s/^[^ ]* //') || exit 2
elif [[ $# -eq 1 && $1 != --range ]]; then
    python3 -B "$copies/check_commit_format.py" --config "$copies/commit-format.json" "$1" || status=$?
    subjects=$(grep -m 1 -Ev '^(#|[[:space:]]*$)' "$1") || true
else
    echo "Usage: $0 <message file> | --range <a>..<b>" >&2
    exit 2
fi

# The settings of ai-slop have no pattern for a scope, so the script checks here that a scope is in lower case.
scopes=$(grep -E '^[a-z]+\(' <<<"$subjects" | grep -Ev '^[a-z]+\([a-z0-9-]+\)') || true
if [[ -n $scopes ]]; then
    printf 'The scope must have only lower-case letters, digits, and hyphens: %s\n' "$scopes" >&2
    [[ $status -ne 0 ]] || status=1
fi
exit "$status"
