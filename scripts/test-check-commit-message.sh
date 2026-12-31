#!/usr/bin/env bash
# Runs scripts/check-commit-message.sh on valid and invalid messages and fails when a result differs from the expected.
set -euo pipefail
cd "$(dirname "$0")"
failures=0

expect() {
    local expected=$1 name=$2 message=$3 file status=0
    file=$(mktemp)
    printf '%b' "$message" >"$file"
    ./check-commit-message.sh "$file" 2>/dev/null || status=$?
    rm -f "$file"
    if [[ $expected == pass && $status -ne 0 ]] || [[ $expected == fail && $status -eq 0 ]]; then
        echo "FAILED: $name (expected $expected, exit code $status)"
        failures=$((failures + 1))
    fi
}

# The words w1 to w<count>, 13 on a line, for a summary of a given length.
words() {
    local count=$1 i text=w1
    for ((i = 2; i <= count; i++)); do
        if (((i - 1) % 13 == 0)); then text+='\n'; else text+=' '; fi
        text+="w$i"
    done
    printf '%s' "$text"
}

valid='fix(data): name the SQL state of a refused value\n\n- PostgreSQL refuses NUL with SQL state 22021, a data\n  exception.\n- The message now names the SQL state.\n'
expect pass "bullets" "$valid"
expect pass "bullets and trailer" "${valid}\nCo-Authored-By: Claude <noreply@anthropic.com>\n"
expect pass "type without scope" 'docs: shorten the README\n\n- Move the API section to the OpenAPI definition.\n'
expect pass "breaking change" 'feat(api)!: require an acting user\n\n- Every endpoint needs an acting user.\n'
expect pass "comment lines" "${valid}# Please enter the commit message.\n"
expect pass "carriage returns" 'docs: fix a typo\r\n\r\n- Correct the name of the task.\r\n'
expect pass "five bullets" 'chore: tidy\n\n- a\n- b\n- c\n- d\n- e\n'
expect pass "72 characters" "docs: $(printf 'x%.0s' {1..66})\n\n- a\n"
expect pass "umlauts count as one character" "docs: $(printf 'ä%.0s' {1..66})\n\n- a\n"
expect pass "summary" 'docs: fix a typo\n\nThe README named the wrong task.\n\n- Correct the name of the task.\n'
expect pass "summary of two lines and trailers" 'docs: fix a typo\n\nThe README named the wrong task of the build,\nwhich the check runs.\n\n- a\n\nCo-Authored-By: Claude <noreply@anthropic.com>\n'
expect pass "abbreviation and version number in the summary" 'build: pin the jar\n\nThe hooks run version 1.6.0 of the jar, e.g. in the commit-msg hook.\n\n- a\n'
expect pass "summary of 25 words" "docs: fix a typo\n\n$(words 25).\n\n- a\n"
expect pass "summary line of 72 characters" "docs: fix a typo\n\nThe README named\n$(printf 'x%.0s' {1..71}).\n\n- a\n"
expect fail "no type" 'Name the SQL state of a refused value\n\n- a\n'
expect fail "unknown type" 'feature: add a chart\n\n- a\n'
expect fail "upper-case scope" 'fix(API): name the state\n\n- a\n'
expect fail "empty scope" 'fix(): name the state\n\n- a\n'
expect fail "subject of 73 characters" "docs: $(printf 'x%.0s' {1..67})\n\n- a\n"
expect fail "period at the end" 'docs: fix a typo.\n\n- a\n'
expect fail "no body" 'docs: fix a typo\n'
expect fail "no blank line" 'docs: fix a typo\n- a\n'
expect fail "summary without bullets" 'docs: fix a typo\n\nThe README named the wrong task.\n'
expect fail "summary and trailers without bullets" 'docs: fix a typo\n\nThe README named the wrong task.\n\nCo-Authored-By: Claude <noreply@anthropic.com>\n'
expect fail "summary without the blank line" 'docs: fix a typo\n\nThe README named the wrong task.\n- Correct the name of the task.\n'
expect fail "summary without a period" 'docs: fix a typo\n\nThe README named the wrong task\n\n- Correct the name of the task.\n'
expect fail "summary of two sentences" 'docs: fix a typo\n\nThe README named the wrong task. It is fixed.\n\n- a\n'
expect fail "summary of 26 words" "docs: fix a typo\n\n$(words 26).\n\n- a\n"
expect fail "code span counts each of its words" "docs: fix a typo\n\n$(words 24) \`gradle check --offline\`.\n\n- a\n"
expect fail "summary of three lines" 'docs: fix a typo\n\nThe README\nnamed the\nwrong task.\n\n- a\n'
expect fail "summary line of 73 characters" "docs: fix a typo\n\nThe README named\n$(printf 'x%.0s' {1..72}).\n\n- a\n"
expect fail "two paragraphs before the bullets" 'docs: fix a typo\n\nThe README named the wrong task.\n\nIt is fixed.\n\n- a\n'
expect fail "bullet before the summary" 'docs: fix a typo\n\n- Correct the name of the task.\n\nThe README named the wrong task.\n'
expect fail "blank line between the bullets after a summary" 'chore: tidy\n\nThe build was slow.\n\n- a\n\n- b\n'
expect fail "six bullets" 'chore: tidy\n\n- a\n- b\n- c\n- d\n- e\n- f\n'
expect pass "bullet of 25 words" "chore: tidy\n\n- $(words 25 | sed 's/\\n/\\n  /')\n"
expect fail "bullet of 26 words" "chore: tidy\n\n- $(words 26 | sed 's/\\n/\\n  /')\n"
expect fail "bullet of three lines" 'chore: tidy\n\n- a\n  b\n  c\n'
expect fail "line of 73 characters" "chore: tidy\n\n- $(printf 'x%.0s' {1..71})\n"
expect fail "blank line between bullets" 'chore: tidy\n\n- a\n\n- b\n'
expect fail "continuation without bullet" 'chore: tidy\n\n  a\n'

# The option --range, in a temporary repository
script=$PWD/check-commit-message.sh
repo=$(mktemp -d)
trap 'rm -rf "$repo"' EXIT
export GIT_AUTHOR_NAME=test GIT_AUTHOR_EMAIL=test@example.org GIT_COMMITTER_NAME=test GIT_COMMITTER_EMAIL=test@example.org
git init -q -b main "$repo"
cd "$repo"

commit() {
    git commit -q --allow-empty -m "$1"
}

expect_range() {
    local expected=$1 name=$2 range=$3 status=0
    "$script" --range "$range" >/dev/null 2>&1 || status=$?
    if [[ $status -ne $expected ]]; then
        echo "FAILED: $name (expected exit code $expected, exit code $status)"
        failures=$((failures + 1))
    fi
}

commit $'docs: fix a typo\n\n- Correct the name of the task.'
expect_range 0 "range" HEAD
expect_range 2 "range with an unknown revision" no-such-revision
commit $'docs(README): fix a typo\n\n- Correct the name of the task.'
expect_range 1 "range with an upper-case scope" HEAD~1..HEAD
commit 'Fix a typo'
expect_range 1 "range with a commit without a type" HEAD~1..HEAD
git switch -q -c side HEAD~2
commit $'docs: fix a second typo\n\n- Correct the name of the class.'
git merge -q --no-ff -m "Merge branch 'main' into side" main
expect_range 0 "range with a merge" 'HEAD^!'
GIT_AUTHOR_EMAIL='49699333+dependabot[bot]@users.noreply.github.com' commit 'Bump a dependency'
expect_range 0 "range with a commit by Dependabot" HEAD~1..HEAD

if ((failures > 0)); then
    echo "$failures test(s) failed."
    exit 1
fi
echo "All tests passed."
