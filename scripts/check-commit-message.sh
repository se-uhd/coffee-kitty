#!/usr/bin/env bash
# Checks commit messages against the format of doc/adr/013-limits-for-text.md with `code-slop check-commit`, whose
# configuration is .claude/code-slop/code-slop.toml.
#
#   scripts/check-commit-message.sh <file>             checks the message in <file>, as the commit-msg hook does
#   scripts/check-commit-message.sh --range <a>..<b>   checks each commit in the range, except Dependabot
#
# Exits with 1 and prints each violation when a message breaks the format.
set -euo pipefail

if [[ ${1:-} == --range && $# -eq 2 ]]; then
    target=(--range "$2")
elif [[ $# -eq 1 && $1 != --range ]]; then
    target=(--message-file "$1")
else
    echo "Usage: $0 <message file> | --range <a>..<b>" >&2
    exit 2
fi

root=$(git rev-parse --show-toplevel)
status=0
# The runner of code-slop finds Java and the jar of mise.toml, also without mise on the PATH, and exits 0 with a note
# when they are missing, because CI checks the commits again (docs/consumers.md of code-slop).
"$(dirname "$0")/../.claude/hooks/code-slop.sh" check-commit --root "$root" "${target[@]}" >&2 || status=$?
# code-slop exits with 2 for a violation, and this script has always exited with 1.
((status == 0)) || exit 1
