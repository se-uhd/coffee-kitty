#!/usr/bin/env bash
# Checks commit messages against the format of doc/adr/013-limits-for-text.md with `code-slop check-commit`, whose
# configuration is .claude/code-slop/code-slop.toml.
#
#   scripts/check-commit-message.sh <file>             checks the message in <file>, as the commit-msg hook does
#   scripts/check-commit-message.sh --range <a>..<b>   checks each commit in the range, except Dependabot
#
# Exits with 1 and prints each violation when a message breaks the format. The jar of code-slop is the file in
# CODE_SLOP_JAR or the jar that `mise install` installs for http:code-slop-cli (mise.toml).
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
jar=${CODE_SLOP_JAR:-}
if [[ -z $jar ]]; then
    jar=$(cd "$root" && mise where http:code-slop-cli 2>/dev/null)/code-slop-cli-$(cd "$root" &&
        mise current http:code-slop-cli 2>/dev/null).jar || true
fi
if [[ ! -f $jar ]]; then
    echo "The jar of code-slop is missing, so the commit message was not checked. Run mise install." >&2
    exit 1
fi
java=$(cd "$root" && mise which java 2>/dev/null) || java=java

status=0
"$java" -XX:TieredStopAtLevel=1 -XX:+UseSerialGC -jar "$jar" check-commit --root "$root" "${target[@]}" >&2 ||
    status=$?
# code-slop exits with 2 for a violation, and this script has always exited with 1.
((status == 0)) || exit 1
